package ca.vinaitsolution.vinamedic.suivi.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Personne ne suit encore l'usager : 404 (il se prend en charge d'abord). */
public class SuiviIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "suivi.suivi-introuvable";

    public SuiviIntrouvable() {
        super(CODE);
    }
}
