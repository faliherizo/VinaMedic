package ca.vinaitsolution.vinamedic.pharmacie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** Aucune période de surveillance n'est en cours : rien à retirer. */
public class HorsSurveillance extends ConflitMetier {

    public static final String CODE = "pharmacie.surveillance.absente";

    public HorsSurveillance() {
        super(CODE);
    }
}
