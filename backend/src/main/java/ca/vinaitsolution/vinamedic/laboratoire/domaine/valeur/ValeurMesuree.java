package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Valeur numérique d'une analyse suivie (VM-08), avec son comparateur éventuel ({@code <5}, {@code 12.4}). Une valeur reçue sous une
 * autre forme n'est jamais devinée : elle n'est pas retenue.
 */
public record ValeurMesuree(String valeur) {

    private static final Pattern FORMAT = Pattern.compile("(<=|>=|<|>|=)?([0-9]{1,6}(\\.[0-9]{1,4})?)");

    public ValeurMesuree {
        if (!estBienFormee(valeur)) {
            throw new IllegalArgumentException("Valeur mesurée mal formée");
        }
    }

    /** La valeur si le texte en a la forme, sinon vide. */
    public static Optional<ValeurMesuree> lire(String texte) {
        return estBienFormee(texte) ? Optional.of(new ValeurMesuree(texte)) : Optional.empty();
    }

    /** Le nombre, sans son comparateur (placement sur l'axe des valeurs). */
    public BigDecimal nombre() {
        Matcher correspondance = FORMAT.matcher(valeur);
        correspondance.matches();
        return new BigDecimal(correspondance.group(2));
    }

    private static boolean estBienFormee(String texte) {
        return texte != null && FORMAT.matcher(texte).matches();
    }
}
