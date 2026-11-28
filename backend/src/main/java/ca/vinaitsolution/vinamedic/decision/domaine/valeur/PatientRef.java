package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Usager visé par une alerte : identifiant interne (UUID), jamais une valeur d'identifiant clinique (ADR 0006). */
public record PatientRef(UUID valeur) {

    public PatientRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
