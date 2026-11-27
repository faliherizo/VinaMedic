package ca.vinaitsolution.vinamedic.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.integration.application.port.IntegrationLecture;
import ca.vinaitsolution.vinamedic.integration.application.requete.ListerConnecteursRequete;
import ca.vinaitsolution.vinamedic.integration.application.vue.ConnecteurVue;

import java.util.List;

public class ListerConnecteursGestionnaire {

    private final IntegrationLecture lecture;

    public ListerConnecteursGestionnaire(IntegrationLecture lecture) {
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<ConnecteurVue> traiter(ListerConnecteursRequete requete) {
        return lecture.connecteurs(requete.locataire());
    }
}
