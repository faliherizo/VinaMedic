package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Modèle de note lu : code, libellés, type de document, corps, activation, version (ETag). */
public record ModeleNoteVue(UUID id, String code, Map<String, String> libelles, String typeDocument, String corps, boolean estActif,
                            long version) {

    public ModeleNoteVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(code, "code");
        libelles = Map.copyOf(libelles);
        Objects.requireNonNull(typeDocument, "typeDocument");
        Objects.requireNonNull(corps, "corps");
    }
}
