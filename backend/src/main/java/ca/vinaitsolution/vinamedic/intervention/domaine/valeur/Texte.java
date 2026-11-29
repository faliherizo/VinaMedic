package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

/**
 * Texte libre borné d'une entrée (recommandation, commentaire, motif) : non vide, rogné, longueur bornée. Renseignement de santé
 * possible : jamais journalisé, et {@code toString()} n'en livre que la longueur.
 */
public record Texte(String valeur) {

    public static final int LONG_MAXIMAL = 2000;
    public static final int MOTIF_MAXIMAL = 500;

    public Texte {
        if (valeur == null || valeur.isBlank() || !valeur.equals(valeur.strip())) {
            throw new IllegalArgumentException("Texte vide ou non rogné");
        }
    }

    public static Texte recommandation(String saisi) {
        return borne(saisi, "recommandation", LONG_MAXIMAL, "intervention.recommandation.invalide");
    }

    public static Texte commentaire(String saisi) {
        return borne(saisi, "commentaire", LONG_MAXIMAL, "intervention.commentaire.invalide");
    }

    public static Texte motif(String saisi) {
        return borne(saisi, "motif", MOTIF_MAXIMAL, "intervention.motif.invalide");
    }

    @Override
    public String toString() {
        return "Texte[" + valeur.length() + " caractères]";
    }

    private static Texte borne(String saisi, String champ, int maximum, String erreur) {
        if (saisi == null || saisi.isBlank() || saisi.strip().length() > maximum) {
            throw ValidationEchouee.surLeChamp(champ, erreur);
        }
        return new Texte(saisi.strip());
    }
}
