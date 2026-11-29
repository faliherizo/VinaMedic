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
        Page<InterventionResumeVue> page = lecture.lister(requete.locataire(), requete.criteres(), requete.pagination());
        Habillage.Contexte contexte = habillage.contexte(requete.locataire());
        return page.convertir(resume -> habillage.resume(contexte, resume));
    }
}
