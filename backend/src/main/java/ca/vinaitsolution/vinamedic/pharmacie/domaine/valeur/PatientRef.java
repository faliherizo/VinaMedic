package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Usager du module patient, désigné par son identifiant : aucune donnée nominative n'entre dans la pharmacie. */
public record PatientRef(UUID valeur) {

    public PatientRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
