package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Ligne d'antibiogramme : antimicrobien testé, interprétation, valeur mesurée, unité et méthode facultatives. Unité et méthode sont
 * retenues telles que transmises si elles ont une forme sûre, sinon absentes (jamais devinées).
 */
public record Sensibilite(CodeAntimicrobien antimicrobien, Interpretation interpretation, Optional<ValeurMesuree> valeur,
                          Optional<String> unite, Optional<String> methode) {

    private static final Pattern UNITE = Pattern.compile("[^\\r\\n|^~\\\\&]{1,20}");
    private static final Pattern METHODE = Pattern.compile("[A-Za-z0-9._-]{1,20}");

    public Sensibilite {
        Objects.requireNonNull(antimicrobien, "antimicrobien");
        Objects.requireNonNull(interpretation, "interpretation");
        Objects.requireNonNull(valeur, "valeur");
        if (unite.filter(texte -> !UNITE.matcher(texte).matches()).isPresent()
                || methode.filter(texte -> !METHODE.matcher(texte).matches()).isPresent()) {
            throw new IllegalArgumentException("Unité ou méthode mal formée");
        }
    }

    /** L'unité transmise (OBX-6.1) si elle a une forme sûre. */
    public static Optional<String> unite(String texte) {
        return Optional.ofNullable(texte).filter(UNITE.asMatchPredicate());
    }

    /** La méthode transmise (OBX-17.1) si elle a une forme de code. */
    public static Optional<String> methode(String texte) {
        return Optional.ofNullable(texte).filter(METHODE.asMatchPredicate());
    }
}
