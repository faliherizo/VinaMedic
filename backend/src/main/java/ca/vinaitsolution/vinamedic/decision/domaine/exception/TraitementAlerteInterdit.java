package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.AccesInterdit;

/**
 * Clore une alerte par une intervention (VM-12) exige la permission de traiter les alertes, comme toute autre transition d'une
 * alerte : la permission de consigner une intervention ne suffit pas (403).
 */
public class TraitementAlerteInterdit extends AccesInterdit {

    public static final String CODE = "decision.alerte.traitement-interdit";

    public TraitementAlerteInterdit() {
        super(CODE);
    }
}
