package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Code local stable d'un antimicrobien, unique dans le tenant (ex. {@code PIP-TAZO}) : il identifie la molécule dans les
 * correspondances des systèmes sources et dans les calculs, et ne change donc jamais.
 */
public record CodeAntimicrobien(String valeur) {

    static final String INVALIDE = "pharmacie.antimicrobien.code-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9_.-]{0,39}");

    public CodeAntimicrobien {
        if (!estValide(valeur)) {
            throw ValidationEchouee.surLeChamp("code", INVALIDE);
        }
    }

    /** Le texte forme-t-il un code ? Un port publié s'en sert pour répondre « inconnu » plutôt que lever une erreur de saisie. */
    public static boolean estValide(String texte) {
        return texte != null && FORMAT.matcher(texte).matches();
    }
}
