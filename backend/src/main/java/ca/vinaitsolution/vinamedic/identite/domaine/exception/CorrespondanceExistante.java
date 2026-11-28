package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/**
 * Ce groupe donne déjà ce rôle.
 */
public class CorrespondanceExistante extends ConflitMetier {

    public static final String CODE = "identite.annuaire.correspondance-existante";

    public CorrespondanceExistante() {
        super(CODE);
    }
}
