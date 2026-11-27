package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Aucun rattachement de ce compte ne porte cet identifiant. */
public class IdentiteExterneIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.externe.introuvable";

    public IdentiteExterneIntrouvable() {
        super(CODE);
    }
}
