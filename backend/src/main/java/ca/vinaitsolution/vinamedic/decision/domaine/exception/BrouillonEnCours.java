package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Un brouillon attend déjà sa décision : il est approuvé ou refusé avant qu'un autre soit rédigé (409). */
public class BrouillonEnCours extends ConflitMetier {

    public static final String CODE = "decision.regle.brouillon-en-cours";

    public BrouillonEnCours() {
        super(CODE);
    }
}
