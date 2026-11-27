package ca.vinaitsolution.vinamedic.patient.application.validator;

import ca.vinaitsolution.vinamedic.patient.application.vue.TypeIdentifiantPatientVue;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.EtatCivil;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.InstallationRef;

import java.util.List;
import java.util.Optional;

/** Demande de création validée : état civil et identifiants conformes à leur type, prêts à être protégés. */
public record CreationPatientValidee(EtatCivil etatCivil, List<Identifiant> identifiants) {

    public CreationPatientValidee {
        identifiants = List.copyOf(identifiants);
    }

    /** Identifiant valide : type, portée, valeur normalisée (en clair, ne quitte pas la transaction de création). */
    public record Identifiant(TypeIdentifiantPatientVue type, Optional<InstallationRef> installation,
                              String valeurNormalisee) {

        @Override
        public String toString() {
            return "Identifiant[type=" + type + ", valeur=***]";
        }
    }
}
