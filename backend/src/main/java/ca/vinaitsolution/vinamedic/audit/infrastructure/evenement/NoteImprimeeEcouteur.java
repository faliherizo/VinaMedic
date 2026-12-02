package ca.vinaitsolution.vinamedic.audit.infrastructure.evenement;

import ca.vinaitsolution.vinamedic.audit.application.commande.ConsignerConsultationCommande;
import ca.vinaitsolution.vinamedic.audit.application.commande.gestionnaire.ConsignerConsultationGestionnaire;
import ca.vinaitsolution.vinamedic.audit.domaine.valeur.NatureConsultation;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteImprimee;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Impression d'une note (VM-13, EF-16) : consignée avant toute lecture des identifiants ; un échec empêche le rendu. */
@Component
public class NoteImprimeeEcouteur {

    private final ConsignerConsultationGestionnaire consignation;

    public NoteImprimeeEcouteur(ConsignerConsultationGestionnaire consignation) {
        this.consignation = consignation;
    }

    @EventListener
    public void consigner(NoteImprimee evenement) {
        consignation.traiter(new ConsignerConsultationCommande(evenement.locataire(), evenement.acteur(),
                new ConsignerConsultationCommande.Objet(NatureConsultation.NOTE_IMPRIMEE, evenement.patient(), evenement.note()),
                Optional.empty()));
    }
}
