package ca.vinaitsolution.vinamedic.audit.infrastructure.evenement;

import ca.vinaitsolution.vinamedic.audit.application.commande.ConsignerConsultationCommande;
import ca.vinaitsolution.vinamedic.audit.application.commande.gestionnaire.ConsignerConsultationGestionnaire;
import ca.vinaitsolution.vinamedic.audit.domaine.valeur.NatureConsultation;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteDeposee;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Dépôt d'une note au dossier (VM-13c, R-3) : consigné avant toute lecture des identifiants ; un échec empêche le dépôt. */
@Component
public class NoteDeposeeEcouteur {

    private final ConsignerConsultationGestionnaire consignation;

    public NoteDeposeeEcouteur(ConsignerConsultationGestionnaire consignation) {
        this.consignation = consignation;
    }

    @EventListener
    public void consigner(NoteDeposee evenement) {
        consignation.traiter(new ConsignerConsultationCommande(evenement.locataire(), evenement.acteur(),
                new ConsignerConsultationCommande.Objet(NatureConsultation.NOTE_DEPOSEE, evenement.patient(), evenement.note()),
                Optional.empty()));
    }
}
