package ca.vinaitsolution.vinamedic.referentiel.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Seule une valeur suspendue se réactive. */
public class ValeurNonSuspendue extends RegleMetierViolee {

    public static final String CODE = "referentiel.valeur.non-suspendue";

    public ValeurNonSuspendue() {
        super(CODE);
    }
}
