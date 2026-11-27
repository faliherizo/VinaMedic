package ca.vinaitsolution.vinamedic.pharmacie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** La molécule est déjà sous surveillance : la période en cours doit d'abord être close. */
public class DejaSousSurveillance extends ConflitMetier {

    public static final String CODE = "pharmacie.surveillance.deja-active";

    public DejaSousSurveillance() {
        super(CODE);
    }
}
