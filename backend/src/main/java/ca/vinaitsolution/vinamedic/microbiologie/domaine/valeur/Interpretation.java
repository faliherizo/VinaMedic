package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.InterpretationIllisible;

import java.util.Arrays;

/**
 * Interprétation d'une sensibilité : ensemble <strong>fermé de la norme</strong> (table HL7 0078, catégories CLSI S, I, R), et non
 * une donnée du tenant — c'est pourquoi une énumération est admise ici (ADR 0043). Toute autre valeur transmise est illisible.
 */
public enum Interpretation {
    S, I, R;

    /** Interprétation transmise en OBX-8 ; illisible si ce n'est ni S, ni I, ni R. */
    public static Interpretation lire(String code) {
        return Arrays.stream(values()).filter(valeur -> valeur.name().equals(code)).findFirst()
                .orElseThrow(InterpretationIllisible::new);
    }
}
