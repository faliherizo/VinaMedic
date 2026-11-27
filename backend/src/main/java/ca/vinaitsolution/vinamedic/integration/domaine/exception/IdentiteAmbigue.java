package ca.vinaitsolution.vinamedic.integration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Plusieurs patients du tenant portent l'identifiant transmis : jamais de fusion silencieuse. */
public class IdentiteAmbigue extends RegleMetierViolee {

    public static final String CODE = "patient.identite.ambigue";

    public IdentiteAmbigue() {
        super(CODE);
    }
}
