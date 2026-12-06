package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Lieu où l'usager séjourne aujourd'hui (VM-27, EF-17) : installation de son séjour en cours (identifiant, code) et unité de son
 * dernier mouvement effectif (identifiant, nom), vide si aucun mouvement effectif ne la désigne. Donnée d'organisation seulement :
 * ni nom, ni identifiant de l'usager (règle 11).
 */
public record LieuUsagerVue(UUID installationId, String installationCode, Optional<Unite> unite) {

    public LieuUsagerVue {
        Objects.requireNonNull(installationId, "installationId");
        Objects.requireNonNull(installationCode, "installationCode");
        Objects.requireNonNull(unite, "unite");
    }

    /** Unité courante et son nom. */
    public record Unite(UUID id, String nom) {
    }
}
