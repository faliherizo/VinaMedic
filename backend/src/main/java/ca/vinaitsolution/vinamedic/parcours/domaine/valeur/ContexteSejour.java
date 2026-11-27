package ca.vinaitsolution.vinamedic.parcours.domaine.valeur;

import java.util.Objects;

/** Ce qui identifie un séjour : le patient, l'installation et le numéro de visite de la source. */
public record ContexteSejour(PatientRef patient, InstallationRef installation, NumeroVisite numero) {

    public ContexteSejour {
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(installation, "installation");
        Objects.requireNonNull(numero, "numero");
    }
}
