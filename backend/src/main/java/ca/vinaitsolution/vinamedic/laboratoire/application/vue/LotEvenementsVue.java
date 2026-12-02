package ca.vinaitsolution.vinamedic.laboratoire.application.vue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Événements positifs lus (VM-16b), au plus la limite demandée ; {@code depasse} : il en existait davantage. */
public record LotEvenementsVue(List<Evenement> elements, boolean depasse) {

    public LotEvenementsVue {
        elements = List.copyOf(elements);
    }

    /** Analyse positive d'un résultat : usager, séjour éventuel, prélèvement. */
    public record Evenement(UUID patient, Optional<UUID> sejour, UUID analyse, LocalDateTime preleveLe) {

        public Evenement {
            Objects.requireNonNull(patient, "patient");
            Objects.requireNonNull(sejour, "sejour");
            Objects.requireNonNull(analyse, "analyse");
            Objects.requireNonNull(preleveLe, "preleveLe");
        }
    }
}
