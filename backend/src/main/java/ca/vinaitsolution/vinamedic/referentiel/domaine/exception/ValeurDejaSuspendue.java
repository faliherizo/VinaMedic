package ca.vinaitsolution.vinamedic.referentiel.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Une valeur suspendue ne se suspend pas une seconde fois. */
public class ValeurDejaSuspendue extends RegleMetierViolee {

    public static final String CODE = "referentiel.valeur.deja-suspendue";

    public ValeurDejaSuspendue() {
        super(CODE);
    }
}
