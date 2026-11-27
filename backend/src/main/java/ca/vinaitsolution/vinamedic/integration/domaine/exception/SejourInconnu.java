package ca.vinaitsolution.vinamedic.integration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le numéro de visite transmis ne désigne aucun séjour de l'installation du connecteur. */
public class SejourInconnu extends RegleMetierViolee {

    public static final String CODE = "integration.sejour.inconnu";

    public SejourInconnu() {
        super(CODE);
    }
}
