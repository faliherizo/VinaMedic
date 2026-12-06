package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.decision.application.port.AlerteLecture;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireAlerteRequete;
import ca.vinaitsolution.vinamedic.decision.application.service.LieuxDesUsagers;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteLocaliseeVue;

import java.util.Optional;
import java.util.Set;

/**
 * Une alerte du tenant et le lieu de son usager (VM-27) ; vide si elle n'existe pas ou appartient à un autre tenant (404 indistinct).
 */
public class LireAlerteGestionnaire {

    private final AlerteLecture lecture;
    private final LieuxDesUsagers lieux;
    private final Horloge horloge;

    public LireAlerteGestionnaire(AlerteLecture lecture, LieuxDesUsagers lieux, Horloge horloge) {
        this.lecture = lecture;
        this.lieux = lieux;
        this.horloge = horloge;
    }

    public Optional<AlerteLocaliseeVue> traiter(LireAlerteRequete requete) {
        return lecture.parId(requete.locataire(), requete.id(), horloge.aujourdhui()).map(alerte -> new AlerteLocaliseeVue(alerte,
                Optional.ofNullable(lieux.de(requete.locataire(), Set.of(alerte.patientId())).get(alerte.patientId()))));
    }
}
