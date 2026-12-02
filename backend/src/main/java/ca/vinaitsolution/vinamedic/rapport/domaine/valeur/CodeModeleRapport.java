package ca.vinaitsolution.vinamedic.rapport.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Code stable d'un modèle de rapport, unique dans le tenant. */
public record CodeModeleRapport(String valeur) {

    public static final String INVALIDE = "rapport.modele.code-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9_.-]{0,39}");

    public CodeModeleRapport {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("code", INVALIDE);
        }
    }
}
