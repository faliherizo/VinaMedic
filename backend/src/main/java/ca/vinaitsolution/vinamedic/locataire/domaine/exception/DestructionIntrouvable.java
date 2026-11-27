package ca.vinaitsolution.vinamedic.locataire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Aucune demande de destruction pour ce tenant. */
public class DestructionIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "locataire.destruction-introuvable";

    public DestructionIntrouvable() {
        super(CODE);
    }
}
