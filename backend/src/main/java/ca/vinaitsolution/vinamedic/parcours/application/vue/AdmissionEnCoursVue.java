package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Admission en cours d'un usager (VM-13) : numéro de visite (imprimé avec son code à barres) et installation du séjour. */
public record AdmissionEnCoursVue(String numeroVisite, UUID installationId) {

    public AdmissionEnCoursVue {
        Objects.requireNonNull(numeroVisite, "numeroVisite");
        Objects.requireNonNull(installationId, "installationId");
    }

    @Override
    public String toString() {
        return "AdmissionEnCoursVue[***]";
    }
}
