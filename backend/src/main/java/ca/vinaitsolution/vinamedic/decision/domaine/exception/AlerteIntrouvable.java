package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Alerte absente du tenant (ou d'un autre tenant : indistinct, 404). */
public class AlerteIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "decision.alerte.introuvable";

    public AlerteIntrouvable() {
        super(CODE);
    }
}
