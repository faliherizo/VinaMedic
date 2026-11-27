package ca.vinaitsolution.vinamedic.notification.infrastructure;

import ca.vinaitsolution.vinamedic.notification.application.port.NotificationLecture;
import ca.vinaitsolution.vinamedic.notification.domaine.port.NotificationRepository;
import ca.vinaitsolution.vinamedic.notification.doublure.NotificationRepositoryContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat de la boîte d'envoi contre Spring Data JPA et PostgreSQL (RLS forcée). */
class NotificationRepositoryAdaptateurTest extends IntegrationPostgres implements NotificationRepositoryContrat {

    @Autowired
    private NotificationRepository notifications;

    @Autowired
    private NotificationLecture lecture;

    @Override
    public NotificationRepository notifications() {
        return notifications;
    }

    @Override
    public NotificationLecture lecture() {
        return lecture;
    }
}
