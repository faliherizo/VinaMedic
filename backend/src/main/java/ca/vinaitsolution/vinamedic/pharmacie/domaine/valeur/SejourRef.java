package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Séjour du module parcours pendant lequel la dose a été administrée. */
public record SejourRef(UUID valeur) {

    public SejourRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
