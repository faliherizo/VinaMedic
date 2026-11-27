package ca.vinaitsolution.vinamedic.configuration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Aucun complément d'aide pour cet écran du tenant (404). */
public class ComplementAideIntrouvable extends RessourceIntrouvable {

    public ComplementAideIntrouvable() {
        super("configuration.aide.introuvable");
    }
}
