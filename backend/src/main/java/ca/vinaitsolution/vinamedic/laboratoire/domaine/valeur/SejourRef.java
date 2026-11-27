package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Séjour pendant lequel le spécimen a été prélevé (module parcours, par son identifiant seulement). */
public record SejourRef(UUID valeur) {

    public SejourRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
