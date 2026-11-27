package ca.vinaitsolution.vinamedic.locataire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Une préfacture validée est figée (MT-10 c, règle 4). */
public class PrefactureFigee extends ConflitMetier {

    public static final String CODE = "locataire.prefacture.deja-validee";

    public PrefactureFigee() {
        super(CODE);
    }
}
