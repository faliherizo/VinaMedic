package ca.vinaitsolution.vinamedic.incident.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Événement de sécurité introuvable dans le tenant. */
public class EvenementIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "incident.evenement-introuvable";

    public EvenementIntrouvable() {
        super(CODE);
    }
}
