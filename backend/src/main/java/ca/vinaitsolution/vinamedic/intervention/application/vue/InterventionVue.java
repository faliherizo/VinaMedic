package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.util.List;
import java.util.Objects;

/** Une intervention et tout son historique, par rang (ajout seul). */
public record InterventionVue(InterventionResumeVue resume, List<EntreeInterventionVue> historique) {

    public InterventionVue {
        Objects.requireNonNull(resume, "resume");
        historique = List.copyOf(historique);
    }
}
