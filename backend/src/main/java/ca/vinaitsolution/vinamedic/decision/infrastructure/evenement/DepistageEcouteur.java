package ca.vinaitsolution.vinamedic.decision.infrastructure.evenement;

import ca.vinaitsolution.vinamedic.decision.application.commande.InscrireUsagerCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.InscrireUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.evenement.AntibiogrammeRecu;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.evenement.AdministrationEnregistree;
import org.springframework.context.event.EventListener;

/**
 * Dépistage sur événement (S1, ADR 0048) : une administration (VM-04) ou un antibiogramme (VM-05) reçus inscrivent l'usager
 * dans la boîte du dépistage, de façon synchrone, <em>dans la transaction de la réception</em> : même connexion, aucune seconde
 * transaction ; une réception annulée n'inscrit rien, et l'accusé n'attend pas l'évaluation, faite ensuite par la consommation de
 * la boîte.
 */
public class DepistageEcouteur {

    private final InscrireUsagerGestionnaire inscription;

    public DepistageEcouteur(InscrireUsagerGestionnaire inscription) {
        this.inscription = inscription;
    }

    @EventListener
    public void administration(AdministrationEnregistree evenement) {
        inscription.traiter(new InscrireUsagerCommande(evenement.locataire(), new PatientRef(evenement.patient()), evenement.jour()));
    }

    /** Un antibiogramme sans usager rapproché ni prélèvement daté n'a rien à dépister. */
    @EventListener
    public void antibiogramme(AntibiogrammeRecu evenement) {
        if (evenement.patient() != null && evenement.preleveLe() != null) {
            inscription.traiter(new InscrireUsagerCommande(evenement.locataire(), new PatientRef(evenement.patient()),
                    evenement.preleveLe().toLocalDate()));
        }
    }
}
