package ca.vinaitsolution.vinamedic.referentiel.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Aucune correspondance de ce catalogue ne porte cet identifiant. */
public class CorrespondanceIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "referentiel.correspondance.introuvable";

    public CorrespondanceIntrouvable() {
        super(CODE);
    }
}
