package ca.vinaitsolution.vinamedic.parcours.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Un séjour clos ne reçoit plus de mouvement ni de sortie. */
public class SejourClos extends RegleMetierViolee {

    public static final String CODE = "parcours.sejour.clos";

    public SejourClos() {
        super(CODE);
    }
}
