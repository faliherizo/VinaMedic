package ca.vinaitsolution.vinamedic.notification.application.vue;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Notification de la boîte d'envoi telle que lue. */
public record NotificationVue(UUID id, String type, String destinataire, String statut, int tentatives, Optional<String> motif,
                              Instant preparee) {
}
