package ca.vinaitsolution.vinamedic.audit.infrastructure.evenement;

import ca.vinaitsolution.vinamedic.audit.application.commande.ConsignerConsultationCommande;
import ca.vinaitsolution.vinamedic.audit.application.commande.gestionnaire.ConsignerConsultationGestionnaire;
import ca.vinaitsolution.vinamedic.audit.domaine.valeur.NatureConsultation;
import ca.vinaitsolution.vinamedic.patient.domaine.evenement.IdentifiantDemasque;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Consigne chaque démasquage, de façon synchrone : une erreur ici fait échouer le démasquage, qui ne rend alors aucune valeur
 * (aucune révélation sans preuve, EF-026).
 */
@Component
public class IdentifiantDemasqueEcouteur {

    private final ConsignerConsultationGestionnaire consignation;

    public IdentifiantDemasqueEcouteur(ConsignerConsultationGestionnaire consignation) {
        this.consignation = consignation;
    }

    @EventListener
    public void consigner(IdentifiantDemasque evenement) {
        ConsignerConsultationCommande.Objet objet = new ConsignerConsultationCommande.Objet(
                NatureConsultation.DEMASQUAGE_IDENTIFIANT, evenement.patient(), evenement.identifiant());
        consignation.traiter(new ConsignerConsultationCommande(evenement.locataire(), evenement.acteur(), objet,
                evenement.motif()));
    }
}
