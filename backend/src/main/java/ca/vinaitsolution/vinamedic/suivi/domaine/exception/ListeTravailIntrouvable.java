package ca.vinaitsolution.vinamedic.suivi.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Liste inconnue du tenant, d'un autre tenant ou hors de la portée de l'utilisateur : 404 indistinct. */
public class ListeTravailIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "suivi.liste-travail-introuvable";

    public ListeTravailIntrouvable() {
        super(CODE);
    }
}
