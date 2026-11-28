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

    /**
     * Ce que le laboratoire a constaté sur le spécimen : organismes et, depuis VM-08, mesures des analyses que le tenant suit (au
     * plus {@value #MESURES_MAXIMALES}).
     */
    public record Constats(ValeurRef specimen, LocalDateTime preleveLe, List<ValeurRef> organismes, List<Mesure> mesures,
                           Classement classement) {

        public static final int MESURES_MAXIMALES = 100;

        public Constats {
            Objects.requireNonNull(specimen, "specimen");
            Objects.requireNonNull(preleveLe, "preleveLe");
            organismes = List.copyOf(organismes);
            mesures = List.copyOf(mesures);
            Objects.requireNonNull(classement, "classement");
            if (mesures.size() > MESURES_MAXIMALES) {
                throw new IllegalArgumentException("Trop de mesures pour une version");
            }
        }

        /** Constats sans classement (ni culture désignée, ni OBR enfant). */
        public Constats(ValeurRef specimen, LocalDateTime preleveLe, List<ValeurRef> organismes, List<Mesure> mesures) {
            this(specimen, preleveLe, organismes, mesures, Classement.AUCUN);
        }

        /** Constats sans analyse suivie ni classement. */
        public Constats(ValeurRef specimen, LocalDateTime preleveLe, List<ValeurRef> organismes) {
            this(specimen, preleveLe, organismes, List.of());
        }
    }

    public VersionResultat {
        Objects.requireNonNull(statut, "statut");
        Objects.requireNonNull(sejour, "sejour");
        Objects.requireNonNull(constats, "constats");
        Objects.requireNonNull(recuLe, "recuLe");
    }
}
