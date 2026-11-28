package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

/**
 * Provenance d'une ligne : système source du connecteur (clé des correspondances), identifiant de l'administration chez la
 * source (clé des corrections) et identifiant de contrôle du message porteur (MSH-10, traçabilité).
 */
public record OrigineAdministration(String systemeSource, String identifiantSource, String controle) {

    public static final String INVALIDE = "pharmacie.administration.origine-invalide";
    static final int SYSTEME = 30;
    static final int IDENTIFIANT = 60;
    static final int CONTROLE = 50;

    public OrigineAdministration {
        exiger(systemeSource, SYSTEME, "systemeSource");
        exiger(identifiantSource, IDENTIFIANT, "identifiantSource");
        exiger(controle, CONTROLE, "controle");
    }

    /** Texte repris d'un message source : non vide, borné, sans caractère de contrôle. */
    static boolean estTexteSource(String texte, int longueur) {
        return texte != null && !texte.isBlank() && texte.length() <= longueur
                && texte.chars().noneMatch(Character::isISOControl);
    }

    private static void exiger(String texte, int longueur, String champ) {
        if (!estTexteSource(texte, longueur)) {
            throw ValidationEchouee.surLeChamp(champ, INVALIDE);
        }
    }

    /** La même administration chez la source, portée par un autre message (correction). */
    public OrigineAdministration parLeMessage(String autreControle) {
        return new OrigineAdministration(systemeSource, identifiantSource, autreControle);
    }
}
