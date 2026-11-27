package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Code ATC de niveau 5 de l'OMS (substance chimique, ex. {@code J01CR05}). La classe ATC est son niveau 4 ({@code J01CR}) : elle
 * se déduit du code, sans liste de classes dans le logiciel.
 */
public record CodeAtc(String valeur) {

    static final String INVALIDE = "pharmacie.antimicrobien.atc-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Z][0-9]{2}[A-Z]{2}[0-9]{2}");
    private static final int LONGUEUR_CLASSE = 5;

    public CodeAtc {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("codeAtc", INVALIDE);
        }
    }

    /** Sous-groupe chimique (niveau 4), p. ex. {@code J01CR} pour {@code J01CR05}. */
    public String classe() {
        return valeur.substring(0, LONGUEUR_CLASSE);
    }
}
