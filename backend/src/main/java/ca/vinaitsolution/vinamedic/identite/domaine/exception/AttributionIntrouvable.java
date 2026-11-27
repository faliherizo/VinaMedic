package ca.vinaitsolution.vinamedic.identite.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Aucune attribution de cet utilisateur ne porte cet identifiant. */
public class AttributionIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.attribution.introuvable";

    public AttributionIntrouvable() {
        super(CODE);
    }
}
