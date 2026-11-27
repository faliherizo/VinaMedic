package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant technique d'un patient dans son tenant. */
public record PatientId(UUID valeur) {

    public PatientId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
