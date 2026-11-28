package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/**
 * Cet utilisateur n'a pas de second facteur.
 */
public class SecondFacteurIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.second-facteur.introuvable";

    public SecondFacteurIntrouvable() {
        super(CODE);
    }
}
