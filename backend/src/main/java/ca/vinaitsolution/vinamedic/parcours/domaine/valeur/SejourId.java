package ca.vinaitsolution.vinamedic.parcours.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record SejourId(UUID valeur) {

    public SejourId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
