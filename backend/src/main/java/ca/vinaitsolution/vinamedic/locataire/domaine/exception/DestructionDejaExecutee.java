package ca.vinaitsolution.vinamedic.locataire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** La destruction de ce tenant est déjà exécutée. */
public class DestructionDejaExecutee extends RegleMetierViolee {

    public static final String CODE = "locataire.destruction-deja-executee";

    public DestructionDejaExecutee() {
        super(CODE);
    }
}
