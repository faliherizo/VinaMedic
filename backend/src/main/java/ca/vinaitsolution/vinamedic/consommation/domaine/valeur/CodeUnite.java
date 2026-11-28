package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

/** Unité d'une quantité : code de valeur du catalogue des unités désigné par la pharmacie (ex. {@code G}, {@code MG}). */
public record CodeUnite(String valeur) {

    static final String INVALIDE = "consommation.conversion.unite-invalide";

    public CodeUnite {
        if (!CodeDimension.estValide(valeur)) {
            throw new IllegalArgumentException("unite");
        }
    }

    /** Lit l'unité saisie ; une forme invalide est refusée sur le champ nommé. */
    public static CodeUnite lire(String texte, String champ) {
        if (!CodeDimension.estValide(texte)) {
            throw ValidationEchouee.surLeChamp(champ, INVALIDE);
        }
        return new CodeUnite(texte);
    }
}
