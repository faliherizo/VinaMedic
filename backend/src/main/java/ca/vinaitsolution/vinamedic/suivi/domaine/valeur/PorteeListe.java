package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Portée d'une liste de travail : une unité, une spécialité (code de l'ADT, 1 à 20 caractères sûrs) ou aucune (liste personnelle).
 * Une portée ne porte que la référence de sa nature.
 */
public record PorteeListe(NaturePortee nature, Optional<UUID> unite, Optional<String> specialite) {

    public static final String INVALIDE = "suivi.liste-travail.portee-invalide";
    public static final String SPECIALITE_INVALIDE = "suivi.liste-travail.specialite-invalide";
    private static final Pattern CODE = Pattern.compile("[A-Za-z0-9._-]{1,20}");

    public PorteeListe {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(unite, "unite");
        Objects.requireNonNull(specialite, "specialite");
        if (unite.isPresent() != (nature == NaturePortee.UNITE)) {
            throw ValidationEchouee.surLeChamp("uniteId", INVALIDE);
        }
        if (specialite.isPresent() != (nature == NaturePortee.SPECIALITE)) {
            throw ValidationEchouee.surLeChamp("specialiteCode", INVALIDE);
        }
        if (specialite.filter(code -> !CODE.matcher(code).matches()).isPresent()) {
            throw ValidationEchouee.surLeChamp("specialiteCode", SPECIALITE_INVALIDE);
        }
    }

    public static PorteeListe unite(UUID unite) {
        return new PorteeListe(NaturePortee.UNITE, Optional.of(unite), Optional.empty());
    }

    public static PorteeListe specialite(String code) {
        return new PorteeListe(NaturePortee.SPECIALITE, Optional.empty(), Optional.of(code));
    }

    public static PorteeListe personnelle() {
        return new PorteeListe(NaturePortee.PERSONNELLE, Optional.empty(), Optional.empty());
    }
}
