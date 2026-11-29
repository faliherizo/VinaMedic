package ca.vinaitsolution.vinamedic.suivi.application.vue;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Liste de travail lue (VM-09) : nom, nature de la portée et sa référence, version (ETag). */
public record ListeTravailVue(UUID id, String nom, String nature, Optional<UUID> uniteId, Optional<String> specialiteCode,
                              long version) {

    public ListeTravailVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(uniteId, "uniteId");
        Objects.requireNonNull(specialiteCode, "specialiteCode");
    }
}
