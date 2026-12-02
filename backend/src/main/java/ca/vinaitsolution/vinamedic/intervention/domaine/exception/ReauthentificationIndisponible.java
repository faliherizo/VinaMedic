package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.AccesInterdit;

/** La session ne permet pas de ressaisir un mot de passe (fournisseur d'identité externe, Q-08) : 403. */
public class ReauthentificationIndisponible extends AccesInterdit {

    public static final String CODE = "intervention.note.reauthentification-indisponible";

    public ReauthentificationIndisponible() {
        super(CODE);
    }
}
