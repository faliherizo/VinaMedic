package ca.vinaitsolution.vinamedic.incident.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.incident.application.port.EvenementSecuriteLecture;
import ca.vinaitsolution.vinamedic.incident.application.requete.ListerEvenementsSecuriteRequete;
import ca.vinaitsolution.vinamedic.incident.application.vue.EvenementSecuriteVue;

/** Registre des événements de sécurité, paginé côté serveur (ST-12 a, règle 5). */
public class ListerEvenementsSecuriteGestionnaire {

    private final EvenementSecuriteLecture lecture;

    public ListerEvenementsSecuriteGestionnaire(EvenementSecuriteLecture lecture) {
        this.lecture = lecture;
    }

    public Page<EvenementSecuriteVue> traiter(ListerEvenementsSecuriteRequete requete) {
        return lecture.lister(requete.locataire(), requete.pagination());
    }
}
