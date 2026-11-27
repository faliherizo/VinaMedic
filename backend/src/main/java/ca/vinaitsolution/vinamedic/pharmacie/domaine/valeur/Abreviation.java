package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Abréviation locale de l'établissement (EF-02), affichée dans les listes et les rapports : 1 à 20 caractères, sans saut de ligne. */
public record Abreviation(String valeur) {

    static final String INVALIDE = "pharmacie.antimicrobien.abreviation-invalide";
    private static final Pattern FORMAT = Pattern.compile("\\S(?:[^\\p{Cntrl}]{0,18}\\S)?");

    public Abreviation {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("abreviation", INVALIDE);
        }
    }
}
