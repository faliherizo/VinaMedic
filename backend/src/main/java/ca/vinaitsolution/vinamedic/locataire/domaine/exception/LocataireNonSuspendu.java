package ca.vinaitsolution.vinamedic.locataire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** On ne détruit qu'un tenant suspendu. */
public class LocataireNonSuspendu extends RegleMetierViolee {

    public static final String CODE = "locataire.non-suspendu";

    public LocataireNonSuspendu() {
        super(CODE);
    }
}
