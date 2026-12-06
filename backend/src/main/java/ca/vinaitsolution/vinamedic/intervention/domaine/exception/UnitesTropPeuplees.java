package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/**
 * Les unités choisies comme filtre comptent plus d'usagers en séjour que la borne de résolution : 422, jamais une liste tronquée
 * en silence (VM-26, ADR 0065).
 */
public class UnitesTropPeuplees extends RegleMetierViolee {

    public static final String CODE = "intervention.filtre.unites-trop-peuplees";

    public UnitesTropPeuplees() {
        super(CODE);
    }
}
