package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Présence d'un usager dans une unité (mouvement de {@code parcours}) : de {@code debut} au mouvement suivant, exclu. */
public record Presence(UUID sejour, UUID patient, Lieu lieu, LocalDateTime debut, Optional<LocalDateTime> fin) {

    public Presence {
        Objects.requireNonNull(sejour, "sejour");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(lieu, "lieu");
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
    }

    /** L'usager est-il dans cette unité à cet instant ? */
    public boolean couvre(LocalDateTime instant) {
        return !instant.isBefore(debut) && fin.map(instant::isBefore).orElse(true);
    }
}
