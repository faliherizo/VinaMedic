package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Présence d'un séjour (de cet usager, dans cette installation) dans une unité sur l'intervalle {@code [debut, fin[}, bornée à la
 * période demandée (VM-14, VM-07).
 */
public record PresenceUniteVue(UUID sejourId, UUID patientId, UUID installationId, UUID uniteId, LocalDateTime debut,
                               LocalDateTime fin) {

    public PresenceUniteVue {
        Objects.requireNonNull(sejourId, "sejourId");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(installationId, "installationId");
        Objects.requireNonNull(uniteId, "uniteId");
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
    }
}
