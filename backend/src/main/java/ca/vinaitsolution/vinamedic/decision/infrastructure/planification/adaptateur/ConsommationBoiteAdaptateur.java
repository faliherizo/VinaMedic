package ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinamedic.decision.application.commande.EvaluerUsagerCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.EvaluerUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.application.vue.UsagerADepisterVue;
import ca.vinaitsolution.vinamedic.decision.infrastructure.proprietes.ProprietesDecision;
import ca.vinaitsolution.vinamedic.locataire.application.port.RepertoireLocatairesActifs;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Consommation de la boîte du dépistage (ADR 0048) : pour chaque tenant actif, un lot d'usagers dus est réservé (transaction
 * courte, {@code SKIP LOCKED} : plusieurs instances se partagent la boîte), puis chaque usager est évalué dans <em>sa</em>
 * transaction et retiré au succès. Un échec est consigné sur l'usager (essai compté, nouvel essai repoussé), journalisé sans
 * donnée, puis signalé une fois les essais épuisés ; il n'empêche jamais de servir les suivants. Mesures : dépistages réussis,
 * en échec et signalés, profondeur de la boîte au dernier passage.
 */
public class ConsommationBoiteAdaptateur {

    public static final String REUSSIS = "vinamedic.decision.depistage.reussis";
    public static final String ECHECS = "vinamedic.decision.depistage.echecs";
    public static final String SIGNALES = "vinamedic.decision.depistage.signales";
    public static final String PROFONDEUR = "vinamedic.decision.boite.profondeur";
    static final int ERREUR_MAXIMALE = 80;

    private static final Logger JOURNAL = LoggerFactory.getLogger(ConsommationBoiteAdaptateur.class);

    /** Ce que la consommation emploie : transactions, horloge, registre des mesures, réglages de la boîte. */
    public record Moyens(TransactionTemplate transaction, Horloge horloge, MeterRegistry mesures, ProprietesDecision.Boite reglages) {
    }

    private final RepertoireLocatairesActifs locataires;
    private final EvaluerUsagerGestionnaire evaluation;
    private final BoiteDepistage boite;
    private final Moyens moyens;
    private final Counter reussis;
    private final Counter echecs;
    private final Counter signales;
    private final AtomicLong profondeur = new AtomicLong();

    public ConsommationBoiteAdaptateur(RepertoireLocatairesActifs locataires, EvaluerUsagerGestionnaire evaluation,
                                       BoiteDepistage boite, Moyens moyens) {
        this.locataires = locataires;
        this.evaluation = evaluation;
        this.boite = boite;
        this.moyens = moyens;
        this.reussis = moyens.mesures().counter(REUSSIS);
        this.echecs = moyens.mesures().counter(ECHECS);
        this.signales = moyens.mesures().counter(SIGNALES);
        Gauge.builder(PROFONDEUR, profondeur, AtomicLong::get).register(moyens.mesures());
    }

    public void consommer() {
        try (ContexteJournal.Portee portee = ContexteJournal.passage("decision.depistage")) {
            Page<String> page = locataires.actifs(new Pagination(1, Pagination.TAILLE_MAXIMALE));
            long total = page.elements().stream().mapToLong(this::servir).sum();
            for (int numero = 2; numero <= page.totalPages(); numero++) {
                total += locataires.actifs(new Pagination(numero, Pagination.TAILLE_MAXIMALE)).elements().stream()
                        .mapToLong(this::servir).sum();
            }
            profondeur.set(total);
        }
    }

    /** Un lot du tenant ; rend la profondeur de sa boîte après le lot (0 si elle n'a pu être lue). */
    private long servir(String locataire) {
        try (ContexteJournal.Portee portee = ContexteJournal.locataire(locataire)) {
            LocataireId tenant = new LocataireId(UUID.fromString(locataire));
            ProprietesDecision.Boite reglages = moyens.reglages();
            List<UsagerADepisterVue> lot = moyens.transaction().execute(etat -> boite.reserver(tenant, new BoiteDepistage.Reservation(
                    moyens.horloge().maintenant(), reglages.reservation(), reglages.lot(), reglages.essaisMaximum())));
            lot.forEach(this::depister);
            return moyens.transaction().execute(etat -> boite.profondeur(tenant));
        } catch (RuntimeException indisponible) {
            JOURNAL.warn("Boîte du dépistage indisponible pour ce tenant : {}", indisponible.getClass().getSimpleName());
            return 0;
        }
    }

    private void depister(UsagerADepisterVue usager) {
        try {
            moyens.transaction().executeWithoutResult(etat -> {
                evaluation.traiter(new EvaluerUsagerCommande(usager.locataire(), usager.patient()));
                boite.retirer(usager);
            });
            reussis.increment();
        } catch (RuntimeException echec) {
            consigner(usager, erreur(echec));
        }
    }

    private void consigner(UsagerADepisterVue usager, String erreur) {
        echecs.increment();
        try {
            int rang = usager.essais() + 1;
            int essais = moyens.transaction().execute(etat -> boite.echouer(usager, moyens.horloge().maintenant()
                    .plus(moyens.reglages().delaiReessai().multipliedBy(rang)), erreur));
            if (essais >= moyens.reglages().essaisMaximum()) {
                signales.increment();
                JOURNAL.error("Dépistage signalé après {} essais en échec : {}", essais, erreur);
                return;
            }
            JOURNAL.warn("Dépistage en échec, essai {} : {}", essais, erreur);
        } catch (RuntimeException indisponible) {
            JOURNAL.warn("Échec du dépistage non consigné ({}) : {}", indisponible.getClass().getSimpleName(), erreur);
        }
    }

    /** Code d'une erreur métier, sinon le nom de la classe : jamais un message, qui pourrait porter une donnée. */
    private static String erreur(RuntimeException echec) {
        String erreur = echec instanceof ExceptionMetier metier ? metier.code() : echec.getClass().getSimpleName();
        return erreur.length() > ERREUR_MAXIMALE ? erreur.substring(0, ERREUR_MAXIMALE) : erreur;
    }
}
