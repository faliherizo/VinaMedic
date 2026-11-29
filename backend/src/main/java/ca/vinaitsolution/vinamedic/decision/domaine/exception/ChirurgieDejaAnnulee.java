package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Le cas chirurgical est déjà annulé : une annulation ne se répète pas (409). */
public class ChirurgieDejaAnnulee extends ConflitMetier {

    public static final String CODE = "decision.chirurgie.deja-annulee";

    public ChirurgieDejaAnnulee() {
        super(CODE);
    }
}
