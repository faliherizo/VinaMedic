package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Contexte clinique d'une visite transmis par l'ADT (ST-16 a, hypothèses H-1 à H-4) : médecin traitant (PV1-7), spécialité (PV1-10),
 * raison d'admission (PV2-3), diagnostic d'admission (DG1). Codes du système source, jamais traduits ici. Le diagnostic, renseignement
 * de santé, n'apparaît dans aucune trace.
 */
public record ContexteCliniqueTransmis(Optional<Medecin> medecinTraitant, Optional<String> specialite, Optional<String> raisonAdmission,
                                       Optional<Diagnostic> diagnostic) {

    public static final ContexteCliniqueTransmis VIDE = new ContexteCliniqueTransmis(Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty());

    public ContexteCliniqueTransmis {
        Objects.requireNonNull(medecinTraitant, "medecinTraitant");
        Objects.requireNonNull(specialite, "specialite");
        Objects.requireNonNull(raisonAdmission, "raisonAdmission");
        Objects.requireNonNull(diagnostic, "diagnostic");
    }

    public boolean estVide() {
        return medecinTraitant.isEmpty() && specialite.isEmpty() && raisonAdmission.isEmpty() && diagnostic.isEmpty();
    }

    /** Médecin désigné par son code dans le système source, nom affichable éventuellement vide. */
    public record Medecin(String code, String nom) {
    }

    /** Diagnostic tel que reçu : code, libellé et système de codage (ex. CIM-10-CA). */
    public record Diagnostic(String code, String libelle, String systeme) {

        @Override
        public String toString() {
            return "Diagnostic[***]";
        }
    }

    @Override
    public String toString() {
        return "ContexteCliniqueTransmis[specialite=" + specialite.orElse("") + ", diagnostic=***]";
    }
}
