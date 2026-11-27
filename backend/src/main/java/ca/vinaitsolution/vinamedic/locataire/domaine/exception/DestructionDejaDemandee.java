package ca.vinaitsolution.vinamedic.locataire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Une seule demande de destruction par tenant. */
public class DestructionDejaDemandee extends RegleMetierViolee {

    public static final String CODE = "locataire.destruction-deja-demandee";

    public DestructionDejaDemandee() {
        super(CODE);
    }
}
