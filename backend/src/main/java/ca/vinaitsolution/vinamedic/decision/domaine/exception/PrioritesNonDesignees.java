package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le tenant n'a pas désigné le catalogue de son échelle de priorité (rôle {@code decision.priorites}) : 422. */
public class PrioritesNonDesignees extends RegleMetierViolee {

    public static final String CODE = "decision.parametres.priorites-non-designees";

    public PrioritesNonDesignees() {
        super(CODE);
    }
}
