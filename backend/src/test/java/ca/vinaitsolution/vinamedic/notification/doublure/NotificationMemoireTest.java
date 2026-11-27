package ca.vinaitsolution.vinamedic.notification.doublure;

import ca.vinaitsolution.vinamedic.notification.application.port.NotificationLecture;
import ca.vinaitsolution.vinamedic.notification.domaine.port.NotificationRepository;

/** Le contrat exécuté contre la doublure en mémoire. */
class NotificationMemoireTest implements NotificationRepositoryContrat {

    private final NotificationMemoire memoire = new NotificationMemoire();

    @Override
    public NotificationRepository notifications() {
        return memoire;
    }

    @Override
    public NotificationLecture lecture() {
        return memoire;
    }
}
