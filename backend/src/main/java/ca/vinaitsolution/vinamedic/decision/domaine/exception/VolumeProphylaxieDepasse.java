package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** La période compte trop de chirurgies pour juger leur conformité à la lecture : 422, jamais un résultat tronqué. */
public class VolumeProphylaxieDepasse extends RegleMetierViolee {

    public static final String CODE = "decision.prophylaxie.volume-depasse";

    public VolumeProphylaxieDepasse() {
        super(CODE);
    }
}
