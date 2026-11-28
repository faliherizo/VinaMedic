package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.util.regex.Pattern;

/**
 * Forme d'un code de valeur de catalogue (molécule, voie, unité) : 1 à 40 caractères, majuscules, chiffres, {@code . _ -}. Une
 * seule règle pour les dimensions textuelles du calcul, jamais une liste de valeurs.
 */
public final class CodeDimension {

    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9_.-]{0,39}");

    private CodeDimension() {
    }

    public static boolean estValide(String texte) {
        return texte != null && FORMAT.matcher(texte).matches();
    }
}
