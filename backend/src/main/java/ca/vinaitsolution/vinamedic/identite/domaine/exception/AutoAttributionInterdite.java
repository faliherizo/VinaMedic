package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Séparation des pouvoirs (ADR 0037) : nul ne s'attribue un rôle à soi-même. */
public class AutoAttributionInterdite extends RegleMetierViolee {

    public static final String CODE = "identite.attribution.auto-attribution";

    public AutoAttributionInterdite() {
        super(CODE);
    }
}
