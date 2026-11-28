package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Clé de dédoublonnage (EF-11) : au plus une alerte ouverte par tenant × usager × règle. */
public record CleAlerte(LocataireId locataire, PatientRef patient, RegleId regle) {

    public CleAlerte {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(regle, "regle");
    }
}
