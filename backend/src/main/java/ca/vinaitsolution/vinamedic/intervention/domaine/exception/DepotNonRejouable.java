package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Seul un dépôt en échec se rejoue : 409. */
public class DepotNonRejouable extends ConflitMetier {

    public static final String CODE = "intervention.depot.non-rejouable";

    public DepotNonRejouable() {
        super(CODE);
    }
}
