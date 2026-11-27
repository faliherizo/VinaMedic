package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

/** Raison donnée par l'utilisateur pour afficher une donnée masquée ; conservée au journal de consultation. */
public record MotifConsultation(String texte) {

    static final int LONGUEUR_MINIMALE = 5;
    static final int LONGUEUR_MAXIMALE = 500;
    static final String INVALIDE = "patient.demasquage.motif-invalide";

    public MotifConsultation {
        if (texte == null || texte.strip().length() < LONGUEUR_MINIMALE || texte.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("motif", INVALIDE);
        }
        texte = texte.strip();
    }
}
