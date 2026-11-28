package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Usager du module patient auquel l'antibiogramme se rattache (identité seulement, jamais un identifiant d'usager). */
public record PatientRef(UUID valeur) {

    public PatientRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
