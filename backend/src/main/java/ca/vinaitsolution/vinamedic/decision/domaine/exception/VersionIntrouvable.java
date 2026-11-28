package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Numéro de version absent de la règle (404). */
public class VersionIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "decision.regle.version-introuvable";

    public VersionIntrouvable() {
        super(CODE);
    }
}
