package ca.vinaitsolution.vinamedic.audit.infrastructure.evenement;

import ca.vinaitsolution.vinamedic.audit.application.commande.ConsignerConsultationCommande;
import ca.vinaitsolution.vinamedic.audit.application.commande.gestionnaire.ConsignerConsultationGestionnaire;
import ca.vinaitsolution.vinamedic.audit.domaine.valeur.NatureConsultation;
import ca.vinaitsolution.vinamedic.suivi.domaine.evenement.LigneTempsConsultee;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Consigne chaque ouverture d'une ligne du temps (VM-08, EF-34), de façon synchrone : une erreur ici fait échouer la consultation,
 * qui ne rend alors aucune donnée (aucune divulgation sans preuve). Aucun motif n'est exigé par la matrice des opérations.
 */
@Component
public class LigneTempsConsulteeEcouteur {

    private final ConsignerConsultationGestionnaire consignation;

    public LigneTempsConsulteeEcouteur(ConsignerConsultationGestionnaire consignation) {
        this.consignation = consignation;
    }

    @EventListener
    public void consigner(LigneTempsConsultee evenement) {
        ConsignerConsultationCommande.Objet objet = new ConsignerConsultationCommande.Objet(NatureConsultation.LIGNE_TEMPS,
                evenement.patient(), evenement.patient());
        consignation.traiter(new ConsignerConsultationCommande(evenement.locataire(), evenement.acteur(), objet,
                Optional.empty()));
    }
}
