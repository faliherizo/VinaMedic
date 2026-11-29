package ca.vinaitsolution.vinamedic.suivi.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** La liste compte déjà le nombre maximal d'usagers ajoutés ou retirés : 422. */
public class ListePleine extends RegleMetierViolee {

    public static final String CODE = "suivi.liste-travail.pleine";

    public ListePleine() {
        super(CODE);
    }
}
