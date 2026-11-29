package ca.vinaitsolution.vinamedic.decision.infrastructure.evenement;

import ca.vinaitsolution.vinamedic.decision.application.commande.InscrireUsagerCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.InscrireUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.evenement.ChirurgieEnregistree;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import org.springframework.context.event.EventListener;

/**
 * Antibioprophylaxie (VM-11, ADR 0051) : un cas chirurgical saisi ou annulé inscrit l'usager à la boîte du dépistage, de façon
 * synchrone, dans la transaction de la saisie (ADR 0048) ; l'évaluation suit à part. Une saisie annulée n'inscrit rien.
 */
public class ProphylaxieEcouteur {

    private final InscrireUsagerGestionnaire inscription;

    public ProphylaxieEcouteur(InscrireUsagerGestionnaire inscription) {
        this.inscription = inscription;
    }

    @EventListener
    public void chirurgie(ChirurgieEnregistree evenement) {
        inscription.traiter(new InscrireUsagerCommande(evenement.locataire(), new PatientRef(evenement.patient()),
                evenement.jourIncision()));
    }
}
