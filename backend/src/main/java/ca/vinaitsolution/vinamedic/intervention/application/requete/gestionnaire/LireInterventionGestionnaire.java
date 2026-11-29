package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.application.requete.LireInterventionRequete;
import ca.vinaitsolution.vinamedic.intervention.application.service.Habillage;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionVue;

import java.util.Optional;

/** Une intervention et tout son historique, habillés ; vide si elle n'existe pas dans le tenant. */
public class LireInterventionGestionnaire {

    private final InterventionLecture lecture;
    private final Habillage habillage;

    public LireInterventionGestionnaire(InterventionLecture lecture, Habillage habillage) {
        this.lecture = lecture;
        this.habillage = habillage;
    }

    public Optional<InterventionVue> traiter(LireInterventionRequete requete) {
        return lecture.parId(requete.locataire(), requete.id())
                .map(lue -> habillage.detail(habillage.contexte(requete.locataire()), lue));
    }
}
