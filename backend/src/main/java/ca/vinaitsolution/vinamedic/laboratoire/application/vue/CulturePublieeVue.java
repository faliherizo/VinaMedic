package ca.vinaitsolution.vinamedic.laboratoire.application.vue;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Culture publiée par {@code ResultatsPatient} (VM-08), en types neutres : spécimen (valeur de catalogue), prélèvement de la version
 * courante et chaque version reçue (numéro à partir de 1, statut, réception, organismes).
 */
public record CulturePublieeVue(UUID resultat, UUID typeSpecimen, LocalDateTime preleveLe, List<Version> versions) {

    public CulturePublieeVue {
        versions = List.copyOf(versions);
    }

    /** Une version reçue de la culture. */
    public record Version(int numero, String statut, Instant recuLe, List<UUID> organismes) {

        public Version {
            organismes = List.copyOf(organismes);
        }
    }
}
