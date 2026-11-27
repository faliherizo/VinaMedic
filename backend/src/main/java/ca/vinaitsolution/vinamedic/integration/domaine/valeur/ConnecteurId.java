package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record ConnecteurId(UUID valeur) {

    public ConnecteurId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
