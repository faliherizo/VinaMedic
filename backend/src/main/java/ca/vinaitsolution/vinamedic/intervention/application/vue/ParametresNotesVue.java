package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Paramètres des notes du tenant : type d'identifiant imprimé comme NAM. */
public record ParametresNotesVue(Optional<UUID> typeAssuranceMaladie) {

    public ParametresNotesVue {
        Objects.requireNonNull(typeAssuranceMaladie, "typeAssuranceMaladie");
    }
}
