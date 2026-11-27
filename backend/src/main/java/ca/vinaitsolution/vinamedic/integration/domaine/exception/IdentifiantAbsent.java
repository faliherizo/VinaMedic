package ca.vinaitsolution.vinamedic.integration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Aucun identifiant transmis ne correspond à un type configuré pour le connecteur. */
public class IdentifiantAbsent extends RegleMetierViolee {

    public static final String CODE = "integration.identifiant-absent";

    public IdentifiantAbsent() {
        super(CODE);
    }
}
