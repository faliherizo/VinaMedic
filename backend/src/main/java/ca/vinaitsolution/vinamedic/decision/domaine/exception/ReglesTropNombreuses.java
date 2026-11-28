package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Nombre maximal de règles du tenant atteint : chaque évaluation les lit toutes (422, borne API4). */
public class ReglesTropNombreuses extends RegleMetierViolee {

    public static final String CODE = "decision.regle.trop-nombreuses";

    public ReglesTropNombreuses() {
        super(CODE);
    }
}
