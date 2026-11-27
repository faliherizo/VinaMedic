package ca.vinaitsolution.vinamedic.notification.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.notification.application.commande.gestionnaire.DefinirDestinatairesGestionnaire;
import ca.vinaitsolution.vinamedic.notification.application.commande.gestionnaire.ExpedierNotificationsGestionnaire;
import ca.vinaitsolution.vinamedic.notification.application.commande.gestionnaire.PreparerNotificationsGestionnaire;
import ca.vinaitsolution.vinamedic.notification.application.port.ExpediteurCourriel;
import ca.vinaitsolution.vinamedic.notification.application.port.NotificationLecture;
import ca.vinaitsolution.vinamedic.notification.application.port.RedactionNotification;
import ca.vinaitsolution.vinamedic.notification.application.requete.gestionnaire.LireDestinatairesGestionnaire;
import ca.vinaitsolution.vinamedic.notification.application.requete.gestionnaire.ListerNotificationsGestionnaire;
import ca.vinaitsolution.vinamedic.notification.domaine.port.DestinatairesRepository;
import ca.vinaitsolution.vinamedic.notification.domaine.port.NotificationRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationNotification {

    @Bean
    DefinirDestinatairesGestionnaire definirDestinatairesGestionnaire(DestinatairesRepository destinataires) {
        return new DefinirDestinatairesGestionnaire(destinataires);
    }

    @Bean
    PreparerNotificationsGestionnaire preparerNotificationsGestionnaire(DestinatairesRepository destinataires,
                                                                        NotificationRepository notifications, GenerateurIdentifiant generateur,
                                                                        Horloge horloge) {
        return new PreparerNotificationsGestionnaire(destinataires, notifications, generateur, horloge);
    }

    @Bean
    ExpedierNotificationsGestionnaire expedierNotificationsGestionnaire(NotificationRepository notifications, RedactionNotification redaction,
                                                                        ExpediteurCourriel expediteur, Horloge horloge) {
        return new ExpedierNotificationsGestionnaire(notifications, redaction, expediteur, horloge);
    }

    @Bean
    LireDestinatairesGestionnaire lireDestinatairesGestionnaire(DestinatairesRepository destinataires) {
        return new LireDestinatairesGestionnaire(destinataires);
    }

    @Bean
    ListerNotificationsGestionnaire listerNotificationsGestionnaire(NotificationLecture lecture) {
        return new ListerNotificationsGestionnaire(lecture);
    }
}
