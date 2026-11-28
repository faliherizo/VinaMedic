package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/** Présence d'un usager dans une unité pendant un séjour : de {@code debut} au mouvement suivant (exclu), en cours si vide. */
public record PresenceUniteVue(UUID sejourId, UUID patientId, UUID installationId, UUID uniteId, LocalDateTime debut,
                               Optional<LocalDateTime> fin) {
}
