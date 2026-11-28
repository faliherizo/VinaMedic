package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresAlertes;
import ca.vinaitsolution.vinamedic.decision.application.port.AlerteLecture;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerAlertesRequete;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteVue;

/** Liste des alertes (EF-11) : rang de priorité d'abord, « nouvelle du jour » au jour de l'horloge. */
public class ListerAlertesGestionnaire {

    private final AlerteLecture lecture;
    private final Horloge horloge;

    public ListerAlertesGestionnaire(AlerteLecture lecture, Horloge horloge) {
        this.lecture = lecture;
        this.horloge = horloge;
    }

    public Page<AlerteVue> traiter(ListerAlertesRequete requete) {
        return lecture.lister(requete.locataire(), new CriteresAlertes(requete.etat(), requete.priorite(), requete.nouvellesDuJour(),
                requete.patient(), horloge.aujourdhui(), requete.pagination()));
    }
}
