package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Cas chirurgical inconnu du tenant, dont celui d'un autre tenant : 404, sans rien révéler. */
public class ChirurgieIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "decision.chirurgie.introuvable";

    public ChirurgieIntrouvable() {
        super(CODE);
    }
}
