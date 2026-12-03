package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Le dépôt n'existe pas dans le tenant : 404. */
public class DepotIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "intervention.depot.introuvable";

    public DepotIntrouvable() {
        super(CODE);
    }
}
