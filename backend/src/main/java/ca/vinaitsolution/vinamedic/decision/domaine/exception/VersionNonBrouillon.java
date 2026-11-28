package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Seul un brouillon s'approuve ou se refuse : une version décidée ne change plus (409, ADR 0041). */
public class VersionNonBrouillon extends ConflitMetier {

    public static final String CODE = "decision.regle.version-non-brouillon";

    public VersionNonBrouillon() {
        super(CODE);
    }
}
