package ca.vinaitsolution.vinamedic.decision.domaine.entite;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Ce que l'on sait d'une clé usager × règle, lu sous son verrou : l'alerte ouverte s'il y en a une, et le jour de la dernière
 * clôture (pour le délai de réarmement).
 */
public record SituationCle(Optional<Alerte> ouverte, Optional<LocalDate> derniereCloture) {

    public static final SituationCle VIERGE = new SituationCle(Optional.empty(), Optional.empty());

    public SituationCle {
        Objects.requireNonNull(ouverte, "ouverte");
        Objects.requireNonNull(derniereCloture, "derniereCloture");
    }
}
