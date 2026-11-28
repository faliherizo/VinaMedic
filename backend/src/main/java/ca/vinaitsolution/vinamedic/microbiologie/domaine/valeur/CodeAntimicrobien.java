package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Code immuable de l'antimicrobien testé, tel que le référentiel des antimicrobiens (VM-01) le publie. */
public record CodeAntimicrobien(String valeur) {

    public static final String INVALIDE = "microbiologie.antimicrobien.code-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9_.-]{0,39}");

    public CodeAntimicrobien {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("antimicrobien", INVALIDE);
        }
    }
}
