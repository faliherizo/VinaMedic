package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/**
 * Premier code de l'enrôlement faux : le second facteur reste en attente.
 */
public class CodeEnrolementInvalide extends RegleMetierViolee {

    public static final String CODE = "identite.second-facteur.code-invalide";

    public CodeEnrolementInvalide() {
        super(CODE);
    }
}
