package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerInterventionsRequete;
import ca.vinaitsolution.vinamedic.intervention.application.service.Habillage;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;

/** Liste paginée des interventions, habillée (libellés courants, noms des auteurs). */
public class ListerInterventionsGestionnaire {

    private final InterventionLecture lecture;
    private final Habillage habillage;

    public ListerInterventionsGestionnaire(InterventionLecture lecture, Habillage habillage) {
        this.lecture = lecture;
        this.habillage = habillage;
    }

    public Page<InterventionResumeVue> traiter(ListerInterventionsRequete requete) {
        return habillage.page(requete.locataire(), lecture.lister(requete.locataire(), requete.criteres(), requete.pagination()));
    }
}
