package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/**
 * Cette plage est déjà déclarée interne.
 */
public class PlageExistante extends ConflitMetier {

    public static final String CODE = "identite.reseau.plage-existante";

    public PlageExistante() {
        super(CODE);
    }
}
