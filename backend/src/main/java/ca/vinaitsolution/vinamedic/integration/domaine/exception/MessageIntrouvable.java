package ca.vinaitsolution.vinamedic.integration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Aucun message reçu du tenant ne porte cet identifiant (dont celui d'un autre tenant : 404 indistinct). */
public class MessageIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "integration.message.introuvable";

    public MessageIntrouvable() {
        super(CODE);
    }
}
