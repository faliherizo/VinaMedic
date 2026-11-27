package ca.vinaitsolution.vinamedic.audit.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record ConsultationSensibleId(UUID valeur) {

    public ConsultationSensibleId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
