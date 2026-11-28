package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/**
 * Aucune plage interne de ce tenant ne porte cet identifiant.
 */
public class PlageIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.reseau.plage-introuvable";

    public PlageIntrouvable() {
        super(CODE);
    }
}
