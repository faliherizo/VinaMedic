package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteClinique;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.jpa.ContexteCliniqueJpa;

import java.util.Optional;

/** Contexte clinique ⇄ colonnes du séjour (ST-16 a) ; une colonne nulle est une valeur absente. */
public final class ParcoursCliniqueMappeur {

    private ParcoursCliniqueMappeur() {
    }

    public static ContexteCliniqueJpa versJpa(ContexteClinique clinique) {
        Optional<ContexteClinique.Medecin> medecin = clinique.medecinTraitant();
        Optional<ContexteClinique.Diagnostic> diagnostic = clinique.diagnostic();
        return new ContexteCliniqueJpa(medecin.map(valeur -> valeur.code().systeme()).orElse(null),
                medecin.map(valeur -> valeur.code().code()).orElse(null), medecin.map(ContexteClinique.Medecin::nom).orElse(null),
                clinique.specialite().map(CodeSource::systeme).orElse(null), clinique.specialite().map(CodeSource::code).orElse(null),
                clinique.raisonAdmission().map(CodeSource::systeme).orElse(null), clinique.raisonAdmission().map(CodeSource::code).orElse(null),
                diagnostic.map(ContexteClinique.Diagnostic::code).orElse(null), diagnostic.map(ContexteClinique.Diagnostic::libelle).orElse(null),
                diagnostic.map(ContexteClinique.Diagnostic::systeme).orElse(null));
    }

    public static ContexteClinique versDomaine(ContexteCliniqueJpa jpa) {
        if (jpa == null) {
            return ContexteClinique.VIDE;
        }
        return new ContexteClinique(code(jpa.medecinSysteme(), jpa.medecinCode())
                .map(code -> new ContexteClinique.Medecin(code, jpa.medecinNom() == null ? "" : jpa.medecinNom())),
                code(jpa.specialiteSysteme(), jpa.specialiteCode()), code(jpa.raisonSysteme(), jpa.raisonCode()),
                Optional.ofNullable(jpa.diagnosticCode()).map(valeur -> new ContexteClinique.Diagnostic(valeur,
                        jpa.diagnosticLibelle() == null ? "" : jpa.diagnosticLibelle(), jpa.diagnosticSysteme() == null ? "" : jpa.diagnosticSysteme())));
    }

    private static Optional<CodeSource> code(String systeme, String code) {
        return Optional.ofNullable(code).map(valeur -> new CodeSource(systeme == null ? "" : systeme, valeur));
    }
}
