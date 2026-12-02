package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un modèle de note (UUID interne, VM-13). */
public record ModeleNoteId(UUID valeur) {

    public ModeleNoteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
