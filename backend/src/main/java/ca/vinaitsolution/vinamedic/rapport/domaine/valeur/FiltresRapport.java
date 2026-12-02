package ca.vinaitsolution.vinamedic.rapport.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Filtres combinés à valeurs multiples (EF-04) : nom du filtre → valeurs, chacune non vide et bornée ; au plus 200 valeurs par
 * filtre. Un filtre sans valeur ne filtre pas et n'est pas conservé.
 */
public record FiltresRapport(Map<String, Set<String>> valeurs) {

    public static final FiltresRapport AUCUN = new FiltresRapport(Map.of());
    public static final int VALEURS_MAXIMALES = 200;
    public static final String INVALIDES = "rapport.filtres.invalides";

    public FiltresRapport {
        if (valeurs == null || valeurs.entrySet().stream().anyMatch(FiltresRapport::estInvalide)) {
            throw ValidationEchouee.surLeChamp("filtres", INVALIDES);
        }
        valeurs = valeurs.entrySet().stream().filter(entree -> !entree.getValue().isEmpty())
                .collect(Collectors.toMap(Map.Entry::getKey, entree -> Set.copyOf(entree.getValue()), (un, autre) -> un, TreeMap::new));
        valeurs = Map.copyOf(valeurs);
    }

    public Set<String> de(String filtre) {
        return Optional.ofNullable(valeurs.get(filtre)).orElse(Set.of());
    }

    private static boolean estInvalide(Map.Entry<String, Set<String>> entree) {
        return entree.getKey() == null || entree.getKey().isBlank() || entree.getValue() == null
                || entree.getValue().size() > VALEURS_MAXIMALES
                || entree.getValue().stream().anyMatch(valeur -> valeur == null || valeur.isBlank() || valeur.length() > 80);
    }
}
