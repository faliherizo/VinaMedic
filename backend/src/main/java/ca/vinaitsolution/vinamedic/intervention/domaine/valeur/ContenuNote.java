package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

/**
 * Texte d'une version de note (EF-14) : non vide, borné. Renseignement de santé : jamais journalisé, et {@code toString()} n'en
 * livre que la longueur.
 */
public record ContenuNote(String valeur) {

    public static final int LONGUEUR_MAXIMALE = 8000;
    public static final String INVALIDE = "intervention.note.contenu-invalide";

    public ContenuNote {
        if (valeur == null || valeur.isBlank() || valeur.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("contenu", INVALIDE);
        }
    }

    @Override
    public String toString() {
        return "ContenuNote[" + valeur.length() + " caractères]";
    }
}
