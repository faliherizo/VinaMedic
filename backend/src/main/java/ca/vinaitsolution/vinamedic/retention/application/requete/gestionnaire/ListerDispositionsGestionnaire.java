package ca.vinaitsolution.vinamedic.retention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.retention.application.port.DispositionLecture;
import ca.vinaitsolution.vinamedic.retention.application.requete.ListerDispositionsRequete;
import ca.vinaitsolution.vinamedic.retention.application.vue.DispositionVue;

/** Demandes de disposition du tenant, paginées côté serveur (MT-08 c, règle 4). */
public class ListerDispositionsGestionnaire {

    private final DispositionLecture lecture;

    public ListerDispositionsGestionnaire(DispositionLecture lecture) {
        this.lecture = lecture;
    }

    public Page<DispositionVue> traiter(ListerDispositionsRequete requete) {
        return lecture.lister(requete.locataire(), requete.pagination());
    }
}
