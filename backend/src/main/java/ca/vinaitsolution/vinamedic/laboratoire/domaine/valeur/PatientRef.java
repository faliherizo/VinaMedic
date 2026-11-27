package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Patient du résultat (module patient, par son identifiant seulement). */
public record PatientRef(UUID valeur) {

    public PatientRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
