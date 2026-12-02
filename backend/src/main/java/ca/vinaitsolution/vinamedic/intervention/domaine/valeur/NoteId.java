package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une note évolutive (UUID interne, VM-13). */
public record NoteId(UUID valeur) {

    public NoteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
