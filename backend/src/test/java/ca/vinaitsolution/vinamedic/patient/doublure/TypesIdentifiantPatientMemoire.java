package ca.vinaitsolution.vinamedic.patient.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.port.TypesIdentifiantPatient;
import ca.vinaitsolution.vinamedic.patient.application.vue.TypeIdentifiantPatientVue;
import ca.vinaitsolution.vinamedic.patient.application.vue.VerificationIdentifiantVue;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/** Doublure du référentiel vu par le module patient : types déclarés par code, avec leur règle de validité. */
public final class TypesIdentifiantPatientMemoire implements TypesIdentifiantPatient {

    private final Map<String, TypeIdentifiantPatientVue> types = new HashMap<>();
    private final Map<String, Predicate<String>> regles = new HashMap<>();

    public TypesIdentifiantPatientMemoire avec(String code, TypeIdentifiantPatientVue type, Predicate<String> regle) {
        types.put(code, type);
        regles.put(code, regle);
        return this;
    }

    @Override
    public Optional<VerificationIdentifiantVue> verifier(LocataireId locataire, String codeType, String valeurSaisie) {
        return Optional.ofNullable(types.get(codeType)).map(type -> new VerificationIdentifiantVue(type,
                regles.get(codeType).test(valeurSaisie), valeurSaisie.replace(" ", "")));
    }

    @Override
    public Optional<TypeIdentifiantPatientVue> type(LocataireId locataire, TypeIdentifiantRef ref) {
        return types.values().stream().filter(type -> type.ref().equals(ref)).findFirst();
    }
}
