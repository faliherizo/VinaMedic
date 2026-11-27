package ca.vinaitsolution.vinamedic.parcours.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Contexte clinique d'un séjour (ST-16 a, règles 1 à 5) : médecin traitant, spécialité, raison d'admission (codes source) et
 * diagnostic d'admission tel que reçu ; tout est facultatif. Le diagnostic n'apparaît dans aucune trace.
 */
public record ContexteClinique(Optional<Medecin> medecinTraitant, Optional<CodeSource> specialite, Optional<CodeSource> raisonAdmission,
                               Optional<Diagnostic> diagnostic) {

    public static final ContexteClinique VIDE = new ContexteClinique(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

    public ContexteClinique {
        Objects.requireNonNull(medecinTraitant, "medecinTraitant");
        Objects.requireNonNull(specialite, "specialite");
        Objects.requireNonNull(raisonAdmission, "raisonAdmission");
        Objects.requireNonNull(diagnostic, "diagnostic");
    }

    /** Règle 1 : une valeur reçue remplace la valeur connue ; une valeur absente la laisse inchangée. */
    public ContexteClinique completer(ContexteClinique recu) {
        return new ContexteClinique(recu.medecinTraitant.or(() -> medecinTraitant), recu.specialite.or(() -> specialite),
                recu.raisonAdmission.or(() -> raisonAdmission), recu.diagnostic.or(() -> diagnostic));
    }

    /** Médecin du système source : code et nom affichable (éventuellement vide). */
    public record Medecin(CodeSource code, String nom) {

        public Medecin {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(nom, "nom");
        }
    }

    /** Diagnostic tel que reçu : code, libellé et système de codage. */
    public record Diagnostic(String code, String libelle, String systeme) {

        public Diagnostic {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(libelle, "libelle");
            Objects.requireNonNull(systeme, "systeme");
        }

        @Override
        public String toString() {
            return "Diagnostic[***]";
        }
    }

    @Override
    public String toString() {
        return "ContexteClinique[diagnostic=***]";
    }
}
