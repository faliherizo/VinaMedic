package ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.ListerAntimicrobiensRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;

/** Référentiel paginé ; l'état « sous surveillance » et les DDD en vigueur sont ceux d'aujourd'hui (horloge injectée). */
public class ListerAntimicrobiensGestionnaire {

    private final AntimicrobienLecture lecture;
    private final Horloge horloge;

    public ListerAntimicrobiensGestionnaire(AntimicrobienLecture lecture, Horloge horloge) {
        this.lecture = lecture;
        this.horloge = horloge;
    }

    public Page<AntimicrobienVue> traiter(ListerAntimicrobiensRequete requete) {
        return lecture.lister(requete.locataire(), horloge.aujourdhui(), requete.pagination());
    }
}
