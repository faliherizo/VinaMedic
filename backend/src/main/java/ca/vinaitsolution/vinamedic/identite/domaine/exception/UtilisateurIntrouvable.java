package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Aucun utilisateur du tenant ne porte cet identifiant. */
public class UtilisateurIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.utilisateur.introuvable";

    public UtilisateurIntrouvable() {
        super(CODE);
    }
}
