package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Antibiogramme lu, avec toutes ses versions par numéro croissant (la dernière est la version courante). */
public record AntibiogrammeVue(UUID id, UUID resultat, String identifiantSource, String numeroIsolat, List<VersionVue> versions) {

    public AntibiogrammeVue {
        versions = List.copyOf(versions);
    }

    /** Version lue : organisme et spécimen (valeurs de catalogue), prélèvement, réception, lignes. */
    public record VersionVue(int numero, String statut, UUID organisme, UUID typeSpecimen, Optional<UUID> sejour,
                             LocalDateTime preleveLe, Instant recuLe, List<SensibiliteVue> sensibilites) {

        public VersionVue {
            sensibilites = List.copyOf(sensibilites);
        }
    }

    /** Ligne lue : code de l'antimicrobien du référentiel, interprétation S/I/R, valeur, unité et méthode facultatives. */
    public record SensibiliteVue(String antimicrobien, String interpretation, Optional<String> valeur, Optional<String> unite,
                                 Optional<String> methode) {
    }
}
