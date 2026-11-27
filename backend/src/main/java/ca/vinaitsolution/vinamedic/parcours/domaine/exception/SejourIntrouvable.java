package ca.vinaitsolution.vinamedic.parcours.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Aucun séjour de ce numéro de visite dans l'installation. */
public class SejourIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "parcours.sejour.introuvable";

    public SejourIntrouvable() {
        super(CODE);
    }
}
