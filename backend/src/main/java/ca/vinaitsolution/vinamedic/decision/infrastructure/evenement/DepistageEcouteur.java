package ca.vinaitsolution.vinamedic.decision.infrastructure.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinamedic.decision.application.commande.EvaluerUsagerCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.EvaluerUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.evenement.AntibiogrammeRecu;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.evenement.AdministrationEnregistree;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Dépistage sur événement (S1, ADR 0048) : une administration (VM-04) ou un antibiogramme (VM-05) reçus déclenchent l'évaluation
 * de l'usager <em>après validation</em> de leur transaction, dans une transaction propre : une réception annulée n'évalue rien,
 * et une évaluation en échec n'annule jamais la réception (journalisée sans donnée, rattrapée par le passage quotidien).
 */
public class DepistageEcouteur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(DepistageEcouteur.class);

    private final EvaluerUsagerGestionnaire evaluation;
    private final TransactionTemplate transactionPropre;

    /** {@code transactionPropre} : propagation {@code REQUIRES_NEW}. */
    public DepistageEcouteur(EvaluerUsagerGestionnaire evaluation, TransactionTemplate transactionPropre) {
        this.evaluation = evaluation;
        this.transactionPropre = transactionPropre;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void administration(AdministrationEnregistree evenement) {
        evaluer(evenement.locataire(), evenement.patient(), evenement.jour());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void antibiogramme(AntibiogrammeRecu evenement) {
        if (evenement.patient() != null && evenement.preleveLe() != null) {
            evaluer(evenement.locataire(), evenement.patient(), evenement.preleveLe().toLocalDate());
        }
    }

    private void evaluer(LocataireId locataire, UUID patient, LocalDate jourDonnee) {
        try (ContexteJournal.Portee portee = ContexteJournal.passage("decision.depistage")) {
            transactionPropre.executeWithoutResult(etat -> evaluation.traiter(new EvaluerUsagerCommande(locataire,
                    new PatientRef(patient), Optional.of(jourDonnee))));
        } catch (DataAccessException indisponible) {
            JOURNAL.warn("Dépistage interrompu : {}", indisponible.getClass().getSimpleName());
        } catch (ExceptionMetier refus) {
            JOURNAL.warn("Dépistage refusé : {}", refus.code());
        } catch (RuntimeException imprevue) {
            JOURNAL.error("Dépistage en échec", imprevue);
        }
    }
}
