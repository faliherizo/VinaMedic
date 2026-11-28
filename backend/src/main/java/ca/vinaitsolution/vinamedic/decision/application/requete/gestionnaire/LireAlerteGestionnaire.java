package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.decision.application.port.AlerteLecture;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireAlerteRequete;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteVue;

import java.util.Optional;

/** Une alerte du tenant ; vide si elle n'existe pas ou appartient à un autre tenant (404 indistinct). */
public class LireAlerteGestionnaire {

    private final AlerteLecture lecture;
    private final Horloge horloge;

    public LireAlerteGestionnaire(AlerteLecture lecture, Horloge horloge) {
        this.lecture = lecture;
        this.horloge = horloge;
    }

    public Optional<AlerteVue> traiter(LireAlerteRequete requete) {
        return lecture.parId(requete.locataire(), requete.id(), horloge.aujourdhui());
    }
}
