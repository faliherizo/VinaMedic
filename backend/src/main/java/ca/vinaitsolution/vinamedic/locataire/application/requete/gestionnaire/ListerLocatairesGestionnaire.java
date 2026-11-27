package ca.vinaitsolution.vinamedic.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.locataire.application.port.LocataireLecture;
import ca.vinaitsolution.vinamedic.locataire.application.requete.ListerLocatairesRequete;
import ca.vinaitsolution.vinamedic.locataire.application.vue.LocataireVue;

public class ListerLocatairesGestionnaire {

    private final LocataireLecture lecture;

    public ListerLocatairesGestionnaire(LocataireLecture lecture) {
        this.lecture = lecture;
    }

    public Page<LocataireVue> traiter(ListerLocatairesRequete requete) {
        return lecture.lister(requete.pagination());
    }
}
