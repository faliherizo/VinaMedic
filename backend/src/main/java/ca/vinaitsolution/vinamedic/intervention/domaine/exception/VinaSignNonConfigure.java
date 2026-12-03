package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Le tenant choisit VinaSign, mais aucune application VinaSign n'est déclarée pour lui au coffre (VM-13e, ADR 0062) : 409. */
public class VinaSignNonConfigure extends ConflitMetier {

    public static final String CODE = "intervention.signature.vinasign-non-configure";

    public VinaSignNonConfigure() {
        super(CODE);
    }
}
