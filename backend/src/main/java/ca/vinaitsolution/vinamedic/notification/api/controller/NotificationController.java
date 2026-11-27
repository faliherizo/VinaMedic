package ca.vinaitsolution.vinamedic.notification.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.notification.api.dto.NotificationReponse;
import ca.vinaitsolution.vinamedic.notification.application.requete.ListerNotificationsRequete;
import ca.vinaitsolution.vinamedic.notification.application.requete.gestionnaire.ListerNotificationsGestionnaire;
import ca.vinaitsolution.vinamedic.notification.application.vue.NotificationVue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Boîte d'envoi des notifications du tenant, de la plus récente à la plus ancienne (MT-08 a, règle 5). */
@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final ContexteLocataire contexte;
    private final ListerNotificationsGestionnaire liste;

    public NotificationController(ContexteLocataire contexte, ListerNotificationsGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping
    public PageReponse<NotificationReponse> lister(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int taille) {
        Page<NotificationVue> lues = liste.traiter(new ListerNotificationsRequete(contexte.locataireId(), new Pagination(page, taille)));
        return new PageReponse<>(lues.elements().stream().map(NotificationController::reponse).toList(), lues.page(), lues.taille(), lues.total(),
                lues.totalPages());
    }

    private static NotificationReponse reponse(NotificationVue vue) {
        return new NotificationReponse(vue.id(), vue.type(), vue.destinataire(), vue.statut(), vue.tentatives(), vue.motif().orElse(null),
                vue.preparee());
    }
}
