package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Note d'une intervention, en résumé : modèle, type de document, état, version courante et sa date, version (ETag). */
public record NoteResumeVue(UUID id, UUID modeleId, String typeDocument, String etat, int versionCourante, Instant modifieeLe,
                            long version) {

    public NoteResumeVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(modeleId, "modeleId");
        Objects.requireNonNull(typeDocument, "typeDocument");
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(modifieeLe, "modifieeLe");
    }
}
