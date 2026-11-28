package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/**
 * Aucun enrôlement du second facteur en cours pour la personne.
 */
public class EnrolementIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.second-facteur.enrolement-introuvable";

    public EnrolementIntrouvable() {
        super(CODE);
    }
}
