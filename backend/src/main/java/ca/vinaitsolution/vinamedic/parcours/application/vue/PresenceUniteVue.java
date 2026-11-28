package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/** Présence d'un séjour dans une unité sur l'intervalle {@code [debut, fin[}, bornée à la période demandée (VM-14). */
public record PresenceUniteVue(UUID sejourId, UUID uniteId, LocalDateTime debut, LocalDateTime fin) {

    public PresenceUniteVue {
        Objects.requireNonNull(sejourId, "sejourId");
        Objects.requireNonNull(uniteId, "uniteId");
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
    }
}
