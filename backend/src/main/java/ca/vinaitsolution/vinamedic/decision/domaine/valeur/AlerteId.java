package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une alerte. */
public record AlerteId(UUID valeur) {

    public AlerteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
