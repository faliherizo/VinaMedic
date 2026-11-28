package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une règle de dépistage du tenant. */
public record RegleId(UUID valeur) {

    public RegleId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
