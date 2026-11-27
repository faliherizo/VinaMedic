package ca.vinaitsolution.vinamedic.parcours.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record UniteRef(UUID valeur) {

    public UniteRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
