package ca.vinaitsolution.vinamedic.notification.doublure;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.notification.domaine.entite.Notification;
import ca.vinaitsolution.vinamedic.notification.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinamedic.notification.domaine.valeur.NotificationId;
import ca.vinaitsolution.vinamedic.notification.domaine.valeur.TypeNotification;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Notifications d'exemple, préparées au moment donné. */
public final class NotificationFabrique {

    public static final Instant MAINTENANT = Instant.parse("2026-11-12T14:00:00Z");

    private NotificationFabrique() {
    }

    /** Horloge arrêtée à {@link #MAINTENANT}. */
    public static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return MAINTENANT;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.of(2026, 11, 12);
            }
        };
    }

    public static Notification preparee(LocataireId locataire, String adresse, Instant le) {
        return Notification.preparer(new Notification.Identite(new NotificationId(UUID.randomUUID()), locataire, TypeNotification.ALERTE_PORTEUR,
                new AdresseCourriel(adresse), le));
    }
}
