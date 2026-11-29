package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Usager visé par une intervention : identifiant interne (UUID), jamais une valeur d'identifiant clinique (ADR 0006). */
public record PatientRef(UUID valeur) {

    public PatientRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
