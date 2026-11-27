package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Une réception acceptée d'un résultat : statut, séjour éventuel, type de spécimen et organismes traduits en valeurs du tenant,
 * moment du prélèvement et de la réception. Une culture négative n'a aucun organisme.
 */
public record VersionResultat(StatutResultat statut, Optional<SejourRef> sejour, Constats constats, Instant recuLe) {

    /** Ce que le laboratoire a constaté sur le spécimen. */
    public record Constats(ValeurRef specimen, LocalDateTime preleveLe, List<ValeurRef> organismes) {

        public Constats {
            Objects.requireNonNull(specimen, "specimen");
            Objects.requireNonNull(preleveLe, "preleveLe");
            organismes = List.copyOf(organismes);
        }
    }

    public VersionResultat {
        Objects.requireNonNull(statut, "statut");
        Objects.requireNonNull(sejour, "sejour");
        Objects.requireNonNull(constats, "constats");
        Objects.requireNonNull(recuLe, "recuLe");
    }
}
