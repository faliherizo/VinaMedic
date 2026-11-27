package ca.vinaitsolution.vinamedic.patient.application.vue;

/** Verdict du référentiel sur une valeur saisie, et sa forme normalisée (celle qui sera protégée). */
public record VerificationIdentifiantVue(TypeIdentifiantPatientVue type, boolean estValide, String valeurNormalisee) {

    @Override
    public String toString() {
        return "VerificationIdentifiantVue[type=" + type + ", estValide=" + estValide + "]";
    }
}
