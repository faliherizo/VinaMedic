package ca.vinaitsolution.vinamedic.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.integration.application.port.IntegrationLecture;
import ca.vinaitsolution.vinamedic.integration.application.requete.ListerExceptionsRequete;
import ca.vinaitsolution.vinamedic.integration.application.vue.MessageVue;

/** Messages en exception à corriger (UI-23) : la source les renvoie une fois la configuration corrigée. */
public class ListerExceptionsGestionnaire {

    private final IntegrationLecture lecture;

    public ListerExceptionsGestionnaire(IntegrationLecture lecture) {
        this.lecture = lecture;
    }

    public Page<MessageVue> traiter(ListerExceptionsRequete requete) {
        return lecture.exceptions(requete.locataire(), requete.pagination());
    }
}
