package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

/**
 * Provenance d'une ligne : connecteur qui l'a reçue et identifiant de l'administration chez lui (ensemble, la clé des corrections et
 * de l'unicité d'un ajout : deux sites aux numéros d'ordre qui se recouvrent ont chacun leur connecteur), système source du
 * connecteur (clé des correspondances) et identifiant de contrôle du message porteur (MSH-10, traçabilité).
 */
public record OrigineAdministration(CleSource cle, String systemeSource, String controle) {

    public static final String INVALIDE = "pharmacie.administration.origine-invalide";
    static final int CONNECTEUR = 40;
    static final int SYSTEME = 30;
    static final int IDENTIFIANT = 60;
    static final int CONTROLE = 50;

    /** Connecteur récepteur et identifiant de l'administration chez la source. */
    public record CleSource(String connecteur, String identifiant) {

        public CleSource {
            exiger(connecteur, CONNECTEUR, "connecteur");
            exiger(identifiant, IDENTIFIANT, "identifiantSource");
        }
    }

    public OrigineAdministration {
        if (cle == null) {
            throw ValidationEchouee.surLeChamp("identifiantSource", INVALIDE);
        }
        exiger(systemeSource, SYSTEME, "systemeSource");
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
        return new OrigineAdministration(cle, systemeSource, autreControle);
    }
}
