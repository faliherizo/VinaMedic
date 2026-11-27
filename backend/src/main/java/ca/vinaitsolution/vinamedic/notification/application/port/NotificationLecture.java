package ca.vinaitsolution.vinamedic.notification.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.notification.application.vue.NotificationVue;

/** Boîte d'envoi du tenant, de la plus récente à la plus ancienne. */
public interface NotificationLecture {

    Page<NotificationVue> lister(LocataireId locataire, Pagination pagination);
}
