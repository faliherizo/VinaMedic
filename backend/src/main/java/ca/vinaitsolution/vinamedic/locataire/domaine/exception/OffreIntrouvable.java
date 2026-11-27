package ca.vinaitsolution.vinamedic.locataire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Aucune offre du catalogue ne porte cet identifiant. */
public class OffreIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "locataire.offre.introuvable";

    public OffreIntrouvable() {
        super(CODE);
    }
}
