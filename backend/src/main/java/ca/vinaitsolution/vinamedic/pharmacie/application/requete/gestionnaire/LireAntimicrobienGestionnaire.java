package ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.LireAntimicrobienRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;

import java.util.Optional;

/** Un antimicrobien, son état du jour et sa version courante ; vide s'il n'est pas du tenant. */
public class LireAntimicrobienGestionnaire {

    private final AntimicrobienLecture lecture;
    private final Horloge horloge;

    public LireAntimicrobienGestionnaire(AntimicrobienLecture lecture, Horloge horloge) {
        this.lecture = lecture;
        this.horloge = horloge;
    }

    public Optional<AntimicrobienVue> traiter(LireAntimicrobienRequete requete) {
        return lecture.lire(requete.locataire(), requete.id(), horloge.aujourdhui());
    }
}
