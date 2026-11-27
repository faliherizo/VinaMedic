package ca.vinaitsolution.vinamedic.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.locataire.application.port.OffreLecture;
import ca.vinaitsolution.vinamedic.locataire.application.requete.ListerOffresRequete;
import ca.vinaitsolution.vinamedic.locataire.application.vue.OffreVue;

import java.util.List;

/** Offres du catalogue, triées par code (MT-10 b, CA-1). */
public class ListerOffresGestionnaire {

    private final OffreLecture lecture;

    public ListerOffresGestionnaire(OffreLecture lecture) {
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<OffreVue> traiter(ListerOffresRequete requete) {
        return lecture.toutes();
    }
}
