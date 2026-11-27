package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDateTime;
import java.util.UUID;

/** Présence d'un autre patient dans une unité où se trouvait le patient index, sur leur intervalle commun (ST-17). */
public record CoPresenceVue(UUID patientId, UUID installationId, UUID uniteId, LocalDateTime debut, LocalDateTime fin) {
}
