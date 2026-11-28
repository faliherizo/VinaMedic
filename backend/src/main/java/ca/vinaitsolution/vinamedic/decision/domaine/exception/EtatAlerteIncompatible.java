package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** L'action ne s'applique pas à l'état actuel de l'alerte (ex. marquer vue une alerte close) : 409. */
public class EtatAlerteIncompatible extends ConflitMetier {

    public static final String CODE = "decision.alerte.etat-incompatible";

    public EtatAlerteIncompatible() {
        super(CODE);
    }
}
