package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Map;

/**
 * Libellés d'un antimicrobien par langue (balise BCP 47) : le français canadien, langue de référence, est obligatoire (EF-02,
 * terminologie de l'établissement).
 */
public record Libelles(Map<String, String> parLangue) {

    public static final String LANGUE_REFERENCE = "fr-CA";
    static final int LONGUEUR_MAXIMALE = 120;
    static final String REFERENCE_ABSENTE = "pharmacie.libelles.francais-requis";
    static final String INVALIDE = "pharmacie.libelles.invalide";

    public Libelles {
        if (parLangue == null || estVide(parLangue.get(LANGUE_REFERENCE))) {
            throw ValidationEchouee.surLeChamp("libelles", REFERENCE_ABSENTE);
        }
        if (parLangue.values().stream().anyMatch(libelle -> estVide(libelle) || libelle.length() > LONGUEUR_MAXIMALE)) {
            throw ValidationEchouee.surLeChamp("libelles", INVALIDE);
        }
        parLangue = Map.copyOf(parLangue);
    }

    private static boolean estVide(String texte) {
        return texte == null || texte.isBlank();
    }
}
