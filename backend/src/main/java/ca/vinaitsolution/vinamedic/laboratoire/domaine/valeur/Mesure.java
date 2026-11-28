package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Mesure d'une analyse suivie (VM-08) : l'analyse est une valeur du catalogue que le tenant désigne pour le rôle
 * {@code laboratoire.analyses-suivies} (FSC, CRP, créatinine, dosages… jamais une liste du logiciel), sa valeur et son unité.
 */
public record Mesure(ValeurRef analyse, ValeurMesuree valeur, Optional<String> unite) {

    private static final Pattern UNITE = Pattern.compile("[^|^~\\\\&]{1,20}");

    public Mesure {
        Objects.requireNonNull(analyse, "analyse");
        Objects.requireNonNull(valeur, "valeur");
        Objects.requireNonNull(unite, "unite");
        if (unite.isPresent() && !UNITE.matcher(unite.get()).matches()) {
            throw new IllegalArgumentException("Unité mal formée");
        }
    }

    /** L'unité transmise (OBX-6.1) si elle compte 1 à 20 caractères sans séparateur HL7, sinon absente (jamais devinée). */
    public static Optional<String> unite(String texte) {
        return Optional.ofNullable(texte).filter(valeur -> UNITE.matcher(valeur).matches());
    }
}
