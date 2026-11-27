package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Invitation inconnue, déjà utilisée ou expirée : même réponse, pour ne rien révéler. */
public class InvitationInvalide extends RegleMetierViolee {

    public static final String CODE = "identite.invitation.invalide";

    public InvitationInvalide() {
        super(CODE);
    }
}
