package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Libellés d'un antimicrobien dans les langues du produit (EF-02) : le français canadien, langue de référence, est obligatoire ;
 * l'anglais canadien est facultatif. Toute autre langue est refusée : elle ne serait ni affichée ni conservée.
 */
public record Libelles(Map<String, String> parLangue) {

    public static final String LANGUE_REFERENCE = "fr-CA";
    public static final String LANGUE_SECONDE = "en-CA";
    static final Set<String> LANGUES = Set.of(LANGUE_REFERENCE, LANGUE_SECONDE);
    static final int LONGUEUR_MAXIMALE = 120;
    static final String REFERENCE_ABSENTE = "pharmacie.libelles.francais-requis";
    static final String INVALIDE = "pharmacie.libelles.invalide";
    static final String LANGUE_NON_PRISE_EN_CHARGE = "pharmacie.libelles.langue-non-prise-en-charge";

    public Libelles {
        if (parLangue == null || estVide(parLangue.get(LANGUE_REFERENCE))) {
            throw ValidationEchouee.surLeChamp("libelles", REFERENCE_ABSENTE);
        }
        if (!LANGUES.containsAll(parLangue.keySet())) {
            throw ValidationEchouee.surLeChamp("libelles", LANGUE_NON_PRISE_EN_CHARGE);
        }
        if (parLangue.values().stream().anyMatch(libelle -> estVide(libelle) || libelle.length() > LONGUEUR_MAXIMALE)) {
            throw ValidationEchouee.surLeChamp("libelles", INVALIDE);
        }
        parLangue = Map.copyOf(parLangue);
    }

    /** Libellés reconstitués des colonnes de la base : l'anglais est absent si la colonne est vide. */
    public static Libelles de(String francais, Optional<String> anglais) {
        return new Libelles(anglais.map(texte -> Map.of(LANGUE_REFERENCE, francais, LANGUE_SECONDE, texte))
                .orElseGet(() -> Map.of(LANGUE_REFERENCE, francais)));
    }

    public String francais() {
        return parLangue.get(LANGUE_REFERENCE);
    }

    public Optional<String> anglais() {
        return Optional.ofNullable(parLangue.get(LANGUE_SECONDE));
    }

    private static boolean estVide(String texte) {
        return texte == null || texte.isBlank();
    }
}
