package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Nombre maximal de versions atteint pour la règle : une nouvelle règle est créée (422, borne API4). */
public class VersionsEpuisees extends RegleMetierViolee {

    public static final String CODE = "decision.regle.versions-epuisees";

    public VersionsEpuisees() {
        super(CODE);
    }
}
