package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record MessageId(UUID valeur) {

    public MessageId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
