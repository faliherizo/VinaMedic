package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Concentration minimale inhibitrice ou diamètre d'inhibition, avec son comparateur éventuel ({@code <=0.5}, {@code 16}). Une valeur
 * reçue sous une autre forme n'est jamais devinée : elle est absente.
 */
public record ValeurMesuree(String valeur) {

    private static final Pattern FORMAT = Pattern.compile("(<=|>=|<|>|=)?[0-9]{1,6}(\\.[0-9]{1,4})?");

    public ValeurMesuree {
        if (!estBienFormee(valeur)) {
            throw new IllegalArgumentException("Valeur mesurée mal formée");
        }
    }

    /** La valeur si le texte en a la forme, sinon vide. */
    public static Optional<ValeurMesuree> lire(String texte) {
        return estBienFormee(texte) ? Optional.of(new ValeurMesuree(texte)) : Optional.empty();
    }

    private static boolean estBienFormee(String texte) {
        return texte != null && FORMAT.matcher(texte).matches();
    }
}
