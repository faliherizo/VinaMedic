package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Corps préétabli d'un modèle (EF-14) : texte et suggestions d'antibiogouvernance du tenant, avec des variables {{nom}} d'un
 * ensemble fermé. Une variable inconnue est refusée à l'enregistrement, jamais au rendu. Le rendu substitue du texte, sans évaluation.
 */
public record CorpsModele(String valeur) {

    public static final int LONGUEUR_MAXIMALE = ContenuNote.LONGUEUR_MAXIMALE;
    public static final String INVALIDE = "intervention.modele.corps-invalide";
    public static final String VARIABLE_INCONNUE = "intervention.modele.variable-inconnue";
    private static final Pattern VARIABLE = Pattern.compile("\\{\\{([^{}]*)}}");

    public CorpsModele {
        if (valeur == null || valeur.isBlank() || valeur.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("corps", INVALIDE);
        }
        Matcher variables = VARIABLE.matcher(valeur);
        while (variables.find()) {
            if (VariableNote.parNom(variables.group(1)).isEmpty()) {
                throw ValidationEchouee.surLeChamp("corps", VARIABLE_INCONNUE);
            }
        }
    }

    /** Corps où chaque variable est remplacée par sa valeur ; une variable sans valeur devient vide. */
    public String rendre(Map<VariableNote, String> valeurs) {
        return VARIABLE.matcher(valeur).replaceAll(variable -> Matcher.quoteReplacement(
                valeurs.getOrDefault(VariableNote.parNom(variable.group(1)).orElseThrow(), "")));
    }

    @Override
    public String toString() {
        return "CorpsModele[" + valeur.length() + " caractères]";
    }
}
