package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.ModeleNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ModeleNoteVue;

import java.util.List;

/** Modèles de note du tenant, par code (au plus 200). */
public class ListerModelesNotesGestionnaire {

    private final ModeleNoteLecture lecture;

    public ListerModelesNotesGestionnaire(ModeleNoteLecture lecture) {
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<ModeleNoteVue> traiter(LocataireId locataire) {
        return lecture.lister(locataire);
    }
}
