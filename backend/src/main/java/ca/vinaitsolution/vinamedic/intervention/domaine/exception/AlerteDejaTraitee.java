package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Une autre intervention répond déjà à cette alerte (index unique, second rideau de la clôture de l'alerte) : 409. */
public class AlerteDejaTraitee extends ConflitMetier {

    public static final String CODE = "intervention.alerte.deja-traitee";

    public AlerteDejaTraitee() {
        super(CODE);
    }
}
