package ca.vinaitsolution.vinamedic.parcours.domaine.valeur;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Présence du patient dans une unité à partir d'un moment (ou sa sortie). Un mouvement annulé (A12, A13) reste dans
 * l'historique, marqué du moment de l'annulation ; il ne compte plus pour la localisation ni la sortie.
 */
public record Mouvement(UniteRef unite, LocalDateTime debut, NatureMouvement nature, Optional<LocalDateTime> annuleLe) {

    public Mouvement {
        Objects.requireNonNull(unite, "unite");
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(annuleLe, "annuleLe");
    }

    public Mouvement(UniteRef unite, LocalDateTime debut, NatureMouvement nature) {
        this(unite, debut, nature, Optional.empty());
    }

    public boolean estEffectif() {
        return annuleLe.isEmpty();
    }

    public Mouvement annule(LocalDateTime moment) {
        return new Mouvement(unite, debut, nature, Optional.of(moment));
    }
}
