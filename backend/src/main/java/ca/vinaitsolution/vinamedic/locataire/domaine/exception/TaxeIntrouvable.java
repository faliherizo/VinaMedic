package ca.vinaitsolution.vinamedic.locataire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Aucune taxe ne porte cet identifiant. */
public class TaxeIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "locataire.taxe.introuvable";

    public TaxeIntrouvable() {
        super(CODE);
    }
}
