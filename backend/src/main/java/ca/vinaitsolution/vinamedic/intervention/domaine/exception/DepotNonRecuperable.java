package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Seul un dépôt en attente de récupération s'accuse : 409 (déposé par HL7, déjà accusé ou en échec). */
public class DepotNonRecuperable extends ConflitMetier {

    public static final String CODE = "intervention.depot.non-recuperable";

    public DepotNonRecuperable() {
        super(CODE);
    }
}
