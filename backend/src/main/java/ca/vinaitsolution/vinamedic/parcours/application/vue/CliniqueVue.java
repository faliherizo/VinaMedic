package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.util.Map;
import java.util.Optional;

/**
 * Contexte clinique d'un séjour à l'affichage (ST-16 a, ADR 0027) : médecin traitant, spécialité et raison d'admission (code source et,
 * s'il existe une correspondance en vigueur, libellés de la valeur du catalogue désigné), diagnostic tel que reçu.
 */
public record CliniqueVue(Optional<MedecinVue> medecinTraitant, Optional<CodeVue> specialite, Optional<CodeVue> raisonAdmission,
                          Optional<DiagnosticVue> diagnostic) {

    public static final CliniqueVue VIDE = new CliniqueVue(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

    public record MedecinVue(String code, String nom) {
    }

    /** Code du système source ; libellés vides : non traduit (aucune correspondance en vigueur ou aucun catalogue désigné). */
    public record CodeVue(String systeme, String code, Map<String, String> libelles) {

        public CodeVue {
            libelles = Map.copyOf(libelles);
        }

        public CodeVue avecLibelles(Map<String, String> traduction) {
            return new CodeVue(systeme, code, traduction);
        }
    }

    public record DiagnosticVue(String code, String libelle, String systeme) {

        @Override
        public String toString() {
            return "DiagnosticVue[***]";
        }
    }

    @Override
    public String toString() {
        return "CliniqueVue[diagnostic=***]";
    }
}
