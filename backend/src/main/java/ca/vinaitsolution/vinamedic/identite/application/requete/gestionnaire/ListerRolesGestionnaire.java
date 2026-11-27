package ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinamedic.identite.application.requete.ListerRolesRequete;
import ca.vinaitsolution.vinamedic.identite.application.vue.RoleVue;

import java.util.List;

public class ListerRolesGestionnaire {

    private final AccesLecture lecture;

    public ListerRolesGestionnaire(AccesLecture lecture) {
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<RoleVue> traiter(ListerRolesRequete requete) {
        return lecture.roles(requete.locataire());
    }
}
