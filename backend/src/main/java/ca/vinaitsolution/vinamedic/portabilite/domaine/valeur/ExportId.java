package ca.vinaitsolution.vinamedic.portabilite.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record ExportId(UUID valeur) {

    public ExportId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
