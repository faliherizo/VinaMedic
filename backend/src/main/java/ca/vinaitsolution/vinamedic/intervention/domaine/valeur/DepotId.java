package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un dépôt de note (VM-13c). */
public record DepotId(UUID valeur) {

    public DepotId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
