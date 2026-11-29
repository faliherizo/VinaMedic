package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une intervention (UUID interne). */
public record InterventionId(UUID valeur) {

    public InterventionId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
