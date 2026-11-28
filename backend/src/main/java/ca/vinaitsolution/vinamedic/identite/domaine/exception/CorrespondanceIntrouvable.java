package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/**
 * Aucune correspondance de ce tenant ne porte cet identifiant.
 */
public class CorrespondanceIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.annuaire.correspondance-introuvable";

    public CorrespondanceIntrouvable() {
        super(CODE);
    }
}
