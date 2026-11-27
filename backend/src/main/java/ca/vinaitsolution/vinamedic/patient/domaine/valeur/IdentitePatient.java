package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Clé complète d'un patient : son identifiant et son tenant (clé primaire composite en base). */
public record IdentitePatient(PatientId id, LocataireId locataire) {

    public IdentitePatient {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
    }
}
