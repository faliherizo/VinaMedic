package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.util.List;

/**
 * Molécules visées par une règle, paramètres communs à toutes les stratégies : codes du référentiel et préfixes ATC (ex.
 * {@code J01DH}). Sans l'un ni l'autre, la règle vise toutes les molécules sous surveillance (le contexte n'en contient pas d'autre).
 */
public record Cible(List<String> molecules, List<String> classesAtc) {

    public static final String MOLECULES = "molecules";
    public static final String CLASSES_ATC = "classesAtc";
    public static final List<DefinitionParametre> DEFINITIONS = List.of(DefinitionParametre.molecules(MOLECULES, false),
            DefinitionParametre.codes(CLASSES_ATC, false));

    public Cible {
        molecules = List.copyOf(molecules);
        classesAtc = List.copyOf(classesAtc);
    }

    public static Cible de(Parametres parametres) {
        return new Cible(parametres.codes(MOLECULES), parametres.codes(CLASSES_ATC));
    }

    public boolean vise(Prise prise) {
        if (molecules.isEmpty() && classesAtc.isEmpty()) {
            return true;
        }
        return molecules.contains(prise.molecule()) || classesAtc.stream().anyMatch(prise.codeAtc()::startsWith);
    }
}
