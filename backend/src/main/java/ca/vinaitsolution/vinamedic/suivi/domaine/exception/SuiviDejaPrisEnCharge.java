package ca.vinaitsolution.vinamedic.suivi.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Quelqu'un suit déjà l'usager : 409 (le suivi se transfère). */
public class SuiviDejaPrisEnCharge extends ConflitMetier {

    public static final String CODE = "suivi.suivi.deja-pris-en-charge";

    public SuiviDejaPrisEnCharge() {
        super(CODE);
    }
}
