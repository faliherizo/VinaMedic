package ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinamedic.decision.application.commande.ReevaluerCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.ReevaluerGestionnaire;
import ca.vinaitsolution.vinamedic.locataire.application.port.RepertoireLocatairesActifs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

/**
 * Passage quotidien du dépistage (ADR 0048) : pour chaque tenant actif, toutes pages du registre parcourues, une transaction courte
 * inscrit à la boîte du dépistage, en deux écritures sans limite, les usagers aux reports échus et les usagers suivis ; aucune
 * évaluation n'est faite ici (chaque usager est évalué dans sa transaction à la consommation de la boîte), aucun verrou n'est tenu
 * pendant le passage. Un tenant en échec est journalisé (sans donnée) et n'empêche pas de servir les suivants. Déclenché par
 * {@code ConfigurationPlanificationDecision}, ou directement par un essai.
 */
public class PassageQuotidienAdaptateur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(PassageQuotidienAdaptateur.class);

    private final RepertoireLocatairesActifs locataires;
    private final ReevaluerGestionnaire reevaluation;
    private final TransactionTemplate transaction;

    public PassageQuotidienAdaptateur(RepertoireLocatairesActifs locataires, ReevaluerGestionnaire reevaluation,
                                      TransactionTemplate transaction) {
        this.locataires = locataires;
        this.reevaluation = reevaluation;
        this.transaction = transaction;
    }

    public void passer() {
        try (ContexteJournal.Portee portee = ContexteJournal.passage("decision.passage-quotidien")) {
            Page<String> page = locataires.actifs(new Pagination(1, Pagination.TAILLE_MAXIMALE));
            page.elements().forEach(this::servir);
            for (int numero = 2; numero <= page.totalPages(); numero++) {
                locataires.actifs(new Pagination(numero, Pagination.TAILLE_MAXIMALE)).elements().forEach(this::servir);
            }
        }
    }

    /** Le tenant servi reste dans le contexte du journal jusqu'à la fin, erreur comprise. */
    private void servir(String locataire) {
        try (ContexteJournal.Portee portee = ContexteJournal.locataire(locataire)) {
            servirSansInterrompre(locataire);
        }
    }

    private void servirSansInterrompre(String locataire) {
        try {
            transaction.executeWithoutResult(etat -> reevaluation.traiter(new ReevaluerCommande(
                    new LocataireId(UUID.fromString(locataire)))));
        } catch (DataAccessException indisponible) {
            JOURNAL.warn("Passage du dépistage interrompu pour ce tenant : {}", indisponible.getClass().getSimpleName());
        } catch (ExceptionMetier refus) {
            JOURNAL.warn("Passage du dépistage refusé pour ce tenant : {}", refus.code());
        } catch (RuntimeException imprevue) {
            JOURNAL.error("Passage du dépistage en échec pour ce tenant", imprevue);
        }
    }
}
