package ca.vinaitsolution.vinamedic.suivi.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Aucune entrée de cet usager dans cette liste : 404. */
public class EntreeIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "suivi.liste-travail.entree-introuvable";

    public EntreeIntrouvable() {
        super(CODE);
    }
}
