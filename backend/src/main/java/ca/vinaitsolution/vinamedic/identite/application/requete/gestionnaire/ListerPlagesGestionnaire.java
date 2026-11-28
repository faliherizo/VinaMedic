package ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.identite.application.port.AnnuaireLecture;
import ca.vinaitsolution.vinamedic.identite.application.requete.ListerPlagesRequete;
import ca.vinaitsolution.vinamedic.identite.application.vue.PlageReseauVue;

/** Lecture paginée pour l'administration des accès (ADR 0045). */
public class ListerPlagesGestionnaire {

    private final AnnuaireLecture lecture;

    public ListerPlagesGestionnaire(AnnuaireLecture lecture) {
        this.lecture = lecture;
    }

    public Page<PlageReseauVue> traiter(ListerPlagesRequete requete) {
        return lecture.plages(requete.locataire(), requete.pagination());
    }
}
