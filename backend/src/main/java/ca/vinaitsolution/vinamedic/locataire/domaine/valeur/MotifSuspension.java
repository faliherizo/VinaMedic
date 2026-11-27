package ca.vinaitsolution.vinamedic.locataire.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

/** Raison d'une suspension, consignée avec elle. */
public record MotifSuspension(String texte) {

    static final int LONGUEUR_MINIMALE = 10;
    static final int LONGUEUR_MAXIMALE = 500;
    static final String INVALIDE = "locataire.motif-invalide";

    public MotifSuspension {
        if (texte == null || texte.strip().length() < LONGUEUR_MINIMALE || texte.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("motif", INVALIDE);
        }
        texte = texte.strip();
    }
}
