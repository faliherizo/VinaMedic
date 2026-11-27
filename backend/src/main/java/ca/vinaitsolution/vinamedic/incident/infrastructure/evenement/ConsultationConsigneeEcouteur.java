package ca.vinaitsolution.vinamedic.incident.infrastructure.evenement;

import ca.vinaitsolution.vinamedic.audit.domaine.evenement.ConsultationConsignee;
import ca.vinaitsolution.vinamedic.incident.application.commande.DetecterAccesAnormalCommande;
import ca.vinaitsolution.vinamedic.incident.application.commande.gestionnaire.DetecterAccesAnormalGestionnaire;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Détecte un accès anormal à chaque consultation consignée (ST-12 a), dans la transaction du démasquage : la détection et son
 * signalement sont validés avec la consultation qu'ils comptent.
 */
@Component
public class ConsultationConsigneeEcouteur {

    private final DetecterAccesAnormalGestionnaire detection;

    public ConsultationConsigneeEcouteur(DetecterAccesAnormalGestionnaire detection) {
        this.detection = detection;
    }

    @EventListener
    public void detecter(ConsultationConsignee consultation) {
        detection.traiter(new DetecterAccesAnormalCommande(consultation.locataire(), consultation.acteur(), consultation.nature()));
    }
}
