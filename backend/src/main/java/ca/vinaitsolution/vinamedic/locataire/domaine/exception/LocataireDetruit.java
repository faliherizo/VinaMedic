package ca.vinaitsolution.vinamedic.locataire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Un tenant dont les données sont détruites ne se réactive pas. */
public class LocataireDetruit extends RegleMetierViolee {

    public static final String CODE = "locataire.detruit";

    public LocataireDetruit() {
        super(CODE);
    }
}
