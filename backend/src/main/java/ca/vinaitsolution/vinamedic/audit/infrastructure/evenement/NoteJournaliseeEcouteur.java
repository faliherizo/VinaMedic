package ca.vinaitsolution.vinamedic.audit.infrastructure.evenement;

import ca.vinaitsolution.vinamedic.audit.application.commande.ConsignerConsultationCommande;
import ca.vinaitsolution.vinamedic.audit.application.commande.gestionnaire.ConsignerConsultationGestionnaire;
import ca.vinaitsolution.vinamedic.audit.domaine.valeur.NatureConsultation;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteJournalisee;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * Piste d'audit des notes évolutives (VM-13, EF-15, EF-34) : génération, modification et signature, consignées dans la transaction de
 * l'écriture (un échec de consignation annule l'écriture). L'élément est la note.
 */
@Component
public class NoteJournaliseeEcouteur {

    private static final Map<String, NatureConsultation> NATURES = Map.of("GENEREE", NatureConsultation.NOTE_GENEREE,
            "MODIFIEE", NatureConsultation.NOTE_MODIFIEE, "SIGNEE", NatureConsultation.NOTE_SIGNEE);

    private final ConsignerConsultationGestionnaire consignation;

    public NoteJournaliseeEcouteur(ConsignerConsultationGestionnaire consignation) {
        this.consignation = consignation;
    }

    @EventListener
    public void consigner(NoteJournalisee evenement) {
        NatureConsultation nature = Optional.ofNullable(NATURES.get(evenement.nature()))
                .orElseThrow(() -> new IllegalArgumentException("Nature de note inconnue"));
        consignation.traiter(new ConsignerConsultationCommande(evenement.locataire(), evenement.acteur(),
                new ConsignerConsultationCommande.Objet(nature, evenement.patient(), evenement.note()), Optional.empty()));
    }
}
