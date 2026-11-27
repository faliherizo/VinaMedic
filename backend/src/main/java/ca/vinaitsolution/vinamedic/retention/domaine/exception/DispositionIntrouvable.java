package ca.vinaitsolution.vinamedic.retention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Demande de disposition absente du tenant (404, comme celle d'un autre tenant). */
public class DispositionIntrouvable extends RessourceIntrouvable {

    public DispositionIntrouvable() {
        super("retention.disposition.introuvable");
    }
}
