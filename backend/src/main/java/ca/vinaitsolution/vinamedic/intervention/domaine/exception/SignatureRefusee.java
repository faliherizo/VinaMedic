package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.AccesInterdit;

/** Mot de passe ressaisi refusé à la signature : 403 (consigné au journal des accès). */
public class SignatureRefusee extends AccesInterdit {

    public static final String CODE = "intervention.note.signature-refusee";

    public SignatureRefusee() {
        super(CODE);
    }
}
