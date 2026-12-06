package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Code d'une règle, unique dans le tenant et immuable : majuscules, chiffres, trait d'union et souligné (2 à 40). */
public record CodeRegle(String valeur) {

    public static final String INVALIDE = "decision.regle.code-invalide";
    /** Forme d'un code de règle, reprise par le filtre des alertes (VM-26). */
    static final Pattern FORME = Pattern.compile("^[A-Z0-9][A-Z0-9_-]{1,39}$");

    public CodeRegle {
        if (valeur == null || !FORME.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("code", INVALIDE);
        }
    }
}
