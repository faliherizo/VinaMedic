package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.intervention.application.port.NoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.requete.LireNoteRequete;
import ca.vinaitsolution.vinamedic.intervention.application.service.HabillageNotes;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteVue;

import java.util.Optional;

/** Une note détaillée, ses auteurs et signataires nommés ; vide : introuvable dans le tenant. */
public class LireNoteGestionnaire {

    private final NoteLecture lecture;
    private final HabillageNotes habillage;

    public LireNoteGestionnaire(NoteLecture lecture, HabillageNotes habillage) {
        this.lecture = lecture;
        this.habillage = habillage;
    }

    public Optional<NoteVue> traiter(LireNoteRequete requete) {
        return lecture.parId(requete.locataire(), requete.id()).map(lue -> habillage.detail(requete.locataire(), lue));
    }
}
