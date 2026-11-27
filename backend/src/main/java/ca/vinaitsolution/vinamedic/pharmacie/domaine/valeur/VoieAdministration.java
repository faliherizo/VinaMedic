package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Voie d'administration : code d'une valeur du catalogue que le tenant a désigné pour les voies (ex. {@code IV}, {@code PO}) ;
 * même forme qu'un code de valeur de catalogue, jamais une liste du logiciel.
 */
public record VoieAdministration(String code) {

    static final String INVALIDE = "pharmacie.ddd.voie-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9_.-]{0,39}");

    public VoieAdministration {
        if (!estValide(code)) {
            throw ValidationEchouee.surLeChamp("voie", INVALIDE);
        }
    }

    /** Le texte forme-t-il une voie ? Un port publié s'en sert pour répondre « inconnu » plutôt que lever une erreur de saisie. */
    public static boolean estValide(String texte) {
        return texte != null && FORMAT.matcher(texte).matches();
    }
}
