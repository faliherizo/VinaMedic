package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Valeurs des paramètres d'une version de règle (EF-19 : donnée versionnée), en texte tel que saisi ; une valeur vide vaut
 * « absente ». Les lectures typées supposent la validation faite par la stratégie ({@code PolitiquesDepistage#valider}).
 */
public record Parametres(Map<String, String> valeurs) {

    public static final String TROP_NOMBREUX = "decision.parametre.trop-nombreux";
    public static final String NOM_INVALIDE = "decision.parametre.inconnu";
    public static final String VALEUR_TROP_LONGUE = "decision.parametre.format-invalide";
    public static final Parametres AUCUN = new Parametres(Map.of());
    static final int NOMBRE_MAXIMAL = 20;
    static final int LONGUEUR_MAXIMALE = 500;
    private static final Pattern NOM = Pattern.compile("^[a-zA-Z]{1,40}$");

    public Parametres {
        if (valeurs.size() > NOMBRE_MAXIMAL) {
            throw ValidationEchouee.surLeChamp("parametres", TROP_NOMBREUX);
        }
        TreeMap<String, String> retenues = new TreeMap<>();
        valeurs.forEach((nom, valeur) -> {
            if (nom == null || !NOM.matcher(nom).matches()) {
                throw ValidationEchouee.surLeChamp("parametres", NOM_INVALIDE);
            }
            if (valeur != null && valeur.length() > LONGUEUR_MAXIMALE) {
                throw ValidationEchouee.surLeChamp("parametres." + nom, VALEUR_TROP_LONGUE);
            }
            if (valeur != null && !valeur.isBlank()) {
                retenues.put(nom, valeur.strip());
            }
        });
        valeurs = Map.copyOf(retenues);
    }

    public Optional<String> valeur(String nom) {
        return Optional.ofNullable(valeurs.get(nom));
    }

    /** @throws IllegalStateException si le paramètre manque : réservé aux paramètres obligatoires déjà validés */
    public int entier(String nom) {
        return Integer.parseInt(valeur(nom).orElseThrow(() -> new IllegalStateException("Paramètre absent : " + nom)));
    }

    public Optional<BigDecimal> decimal(String nom) {
        return valeur(nom).map(BigDecimal::new);
    }

    /** Codes d'une liste, dans l'ordre saisi et sans doublon ; vide si le paramètre est absent. */
    public List<String> codes(String nom) {
        return valeur(nom).map(texte -> Arrays.stream(texte.split(",")).map(String::strip).distinct().toList())
                .orElse(List.of());
    }
}
