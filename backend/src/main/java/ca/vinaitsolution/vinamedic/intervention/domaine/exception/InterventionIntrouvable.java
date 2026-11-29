package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Intervention absente ou d'un autre tenant : 404, sans distinction. */
public class InterventionIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "intervention.introuvable";

    public InterventionIntrouvable() {
        super(CODE);
    }
}
