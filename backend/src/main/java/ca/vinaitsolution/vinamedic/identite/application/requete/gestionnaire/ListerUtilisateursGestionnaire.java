package ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinamedic.identite.application.requete.ListerUtilisateursRequete;
import ca.vinaitsolution.vinamedic.identite.application.vue.UtilisateurVue;

public class ListerUtilisateursGestionnaire {

    private final AccesLecture lecture;

    public ListerUtilisateursGestionnaire(AccesLecture lecture) {
        this.lecture = lecture;
    }

    public Page<UtilisateurVue> traiter(ListerUtilisateursRequete requete) {
        return lecture.utilisateurs(requete.locataire(), requete.pagination());
    }
}
