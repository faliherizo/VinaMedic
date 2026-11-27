package ca.vinaitsolution.vinamedic.parcours.application.critere;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Liste des séjours d'une installation admis dans une période (ST-16 a, règle 6) : filtres facultatifs par code de spécialité, code du
 * médecin traitant, durée en jours, sexe et âge à l'admission (ST-20) ; tri sur liste blanche ; page bornée. La durée d'un séjour en cours court jusqu'à {@code maintenant}.
 */
public record CriteresSejours(UUID installation, Periode periode, Filtres filtres, Tri tri, Pagination pagination, LocalDateTime maintenant) {

    public CriteresSejours {
        Objects.requireNonNull(installation, "installation");
        Objects.requireNonNull(periode, "periode");
        Objects.requireNonNull(filtres, "filtres");
        Objects.requireNonNull(tri, "tri");
        Objects.requireNonNull(pagination, "pagination");
        Objects.requireNonNull(maintenant, "maintenant");
    }

    /** Jours d'admission, bornes incluses. */
    public record Periode(LocalDate debut, LocalDate fin) {
    }

    public record Filtres(Optional<String> specialite, Optional<String> medecin, Optional<Integer> dureeMinimale,
                          Optional<Integer> dureeMaximale, Profil profil) {

        /** Filtres sans critère de profil. */
        public Filtres(Optional<String> specialite, Optional<String> medecin, Optional<Integer> dureeMinimale, Optional<Integer> dureeMaximale) {
            this(specialite, medecin, dureeMinimale, dureeMaximale, Profil.AUCUN);
        }
    }

    /** ST-20 : code de sexe reçu (égalité) et âge à l'admission, bornes incluses ; un séjour sans la donnée ne répond pas au filtre. */
    public record Profil(Optional<String> sexe, Optional<Integer> ageMinimal, Optional<Integer> ageMaximal) {

        public static final Profil AUCUN = new Profil(Optional.empty(), Optional.empty(), Optional.empty());
    }

    public record Tri(ChampTriSejour champ, boolean estDescendant) {
    }
}
