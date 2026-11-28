package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

/** Système source et identifiant du résultat chez la source (OBR-3.1), comme le laboratoire les a reçus. */
public record OrigineAntibiogramme(String systemeSource, String identifiant) {

    public static final String INVALIDE = "microbiologie.antibiogramme.origine-invalide";
    static final int LONGUEUR_SYSTEME = 30;
    static final int LONGUEUR_IDENTIFIANT = 50;

    public OrigineAntibiogramme {
        if (estInvalide(systemeSource, LONGUEUR_SYSTEME) || estInvalide(identifiant, LONGUEUR_IDENTIFIANT)) {
            throw ValidationEchouee.surLeChamp("origine", INVALIDE);
        }
    }

    private static boolean estInvalide(String texte, int longueur) {
        return texte == null || texte.isBlank() || texte.length() > longueur;
    }
}
