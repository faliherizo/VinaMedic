package ca.vinaitsolution.vinamedic.suivi.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le tenant compte déjà le nombre maximal de listes de travail : 422. */
public class ListesTropNombreuses extends RegleMetierViolee {

    public static final String CODE = "suivi.liste-travail.trop-nombreuses";

    public ListesTropNombreuses() {
        super(CODE);
    }
}
