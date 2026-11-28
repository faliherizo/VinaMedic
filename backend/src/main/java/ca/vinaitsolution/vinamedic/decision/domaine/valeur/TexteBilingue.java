package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Texte du tenant dans les langues du produit (EF-01) : le français canadien est obligatoire, l'anglais canadien facultatif ;
 * toute autre langue est refusée. Les erreurs sont rapportées au champ de la demande, jamais avec la valeur reçue.
 */
public record TexteBilingue(Map<String, String> parLangue) {

    public static final String FRANCAIS = "fr-CA";
    public static final String ANGLAIS = "en-CA";
    public static final String INVALIDE = "decision.texte.invalide";
    private static final Set<String> LANGUES = Set.of(FRANCAIS, ANGLAIS);

    public TexteBilingue {
        parLangue = Map.copyOf(parLangue);
    }

    /** @throws ValidationEchouee sur {@code champ} si le français manque, une langue est inconnue, un texte vide ou trop long */
    public static TexteBilingue lire(String champ, int longueurMaximale, Map<String, String> parLangue) {
        boolean valide = parLangue != null && parLangue.containsKey(FRANCAIS) && LANGUES.containsAll(parLangue.keySet())
                && parLangue.values().stream().allMatch(texte -> texte != null && !texte.isBlank()
                        && texte.length() <= longueurMaximale);
        if (!valide) {
            throw ValidationEchouee.surLeChamp(champ, INVALIDE);
        }
        return new TexteBilingue(parLangue);
    }

    /** Texte reconstitué des colonnes de la base : l'anglais est absent si la colonne est vide. */
    public static TexteBilingue de(String francais, Optional<String> anglais) {
        return new TexteBilingue(anglais.map(texte -> Map.of(FRANCAIS, francais, ANGLAIS, texte))
                .orElseGet(() -> Map.of(FRANCAIS, francais)));
    }

    public String francais() {
        return parLangue.get(FRANCAIS);
    }

    public Optional<String> anglais() {
        return Optional.ofNullable(parLangue.get(ANGLAIS));
    }
}
