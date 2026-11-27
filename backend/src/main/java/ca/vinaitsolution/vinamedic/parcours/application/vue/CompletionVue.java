package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.util.Objects;
import java.util.Optional;

/**
 * Contexte clinique transmis pour un séjour désigné par son installation et son numéro de visite (ST-16 a, règles 1 et 2) : codes du
 * système source, jamais traduits par l'appelant. Le diagnostic n'apparaît dans aucune trace.
 */
public record CompletionVue(String installationId, String numeroVisite, String systemeSource, Clinique clinique) {

    public CompletionVue {
        Objects.requireNonNull(clinique, "clinique");
    }

    /** Médecin traitant (code, nom), spécialité, raison d'admission, diagnostic (code, libellé, système) ; tous facultatifs. */
    public record Clinique(Optional<Medecin> medecinTraitant, Optional<String> specialite, Optional<String> raisonAdmission,
                           Optional<Diagnostic> diagnostic) {
    }

    public record Medecin(String code, String nom) {
    }

    public record Diagnostic(String code, String libelle, String systeme) {

        @Override
        public String toString() {
            return "Diagnostic[***]";
        }
    }

    @Override
    public String toString() {
        return "CompletionVue[installationId=" + installationId + ", clinique=***]";
    }
}
