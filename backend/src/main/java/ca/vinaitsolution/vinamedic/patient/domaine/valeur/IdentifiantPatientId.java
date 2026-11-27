package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant technique d'un identifiant de patient (ligne), distinct de sa valeur. */
public record IdentifiantPatientId(UUID valeur) {

    public IdentifiantPatientId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
