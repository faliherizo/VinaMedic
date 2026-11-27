package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDateTime;
import java.util.UUID;

/** Un séjour, son patient, son installation et son admission, en types neutres (ST-01 bis, ST-03). */
public record SejourRefVue(UUID id, UUID patientId, UUID installationId, LocalDateTime admisLe) {
}
