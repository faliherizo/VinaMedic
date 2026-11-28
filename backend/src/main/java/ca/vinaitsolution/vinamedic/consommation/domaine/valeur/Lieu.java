package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Unité de soins et son installation : lieu d'attribution d'une dose et d'un jour-présence. */
public record Lieu(UUID installation, UUID unite) {

    public Lieu {
        Objects.requireNonNull(installation, "installation");
        Objects.requireNonNull(unite, "unite");
    }
}
