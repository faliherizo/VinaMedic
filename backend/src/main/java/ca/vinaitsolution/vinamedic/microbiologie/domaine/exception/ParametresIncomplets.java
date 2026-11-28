package ca.vinaitsolution.vinamedic.microbiologie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le tenant n'a pas désigné le catalogue des antibiotiques (ou celui des organismes du laboratoire) : rien ne se traduit. */
public class ParametresIncomplets extends RegleMetierViolee {

    public static final String CODE = "microbiologie.parametres.incomplets";

    public ParametresIncomplets() {
        super(CODE);
    }
}
