package ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.identite.application.port.AnnuaireLecture;
import ca.vinaitsolution.vinamedic.identite.application.requete.ListerCorrespondancesGroupeRequete;
import ca.vinaitsolution.vinamedic.identite.application.vue.CorrespondanceGroupeVue;

/** Lecture paginée pour l'administration des accès (ADR 0045). */
public class ListerCorrespondancesGroupeGestionnaire {

    private final AnnuaireLecture lecture;

    public ListerCorrespondancesGroupeGestionnaire(AnnuaireLecture lecture) {
        this.lecture = lecture;
    }

    public Page<CorrespondanceGroupeVue> traiter(ListerCorrespondancesGroupeRequete requete) {
        return lecture.correspondances(requete.locataire(), requete.pagination());
    }
}
