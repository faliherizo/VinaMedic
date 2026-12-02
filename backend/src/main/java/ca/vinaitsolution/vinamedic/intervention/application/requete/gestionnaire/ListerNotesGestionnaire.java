package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.NoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerNotesRequete;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteResumeVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.InterventionIntrouvable;

import java.util.List;

/** Notes d'une intervention, de la plus récente à la plus ancienne ; intervention d'un autre tenant : 404. */
public class ListerNotesGestionnaire {

    private final InterventionLecture interventions;
    private final NoteLecture notes;

    public ListerNotesGestionnaire(InterventionLecture interventions, NoteLecture notes) {
        this.interventions = interventions;
        this.notes = notes;
    }

    @ReferentielBorne
    public List<NoteResumeVue> traiter(ListerNotesRequete requete) {
        if (interventions.parId(requete.locataire(), requete.intervention()).isEmpty()) {
            throw new InterventionIntrouvable();
        }
        return notes.parIntervention(requete.locataire(), requete.intervention());
    }
}
