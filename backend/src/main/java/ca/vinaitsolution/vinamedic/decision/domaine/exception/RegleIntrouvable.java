package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Règle absente du tenant (ou d'un autre tenant : indistinct, 404). */
public class RegleIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "decision.regle.introuvable";

    public RegleIntrouvable() {
        super(CODE);
    }
}
