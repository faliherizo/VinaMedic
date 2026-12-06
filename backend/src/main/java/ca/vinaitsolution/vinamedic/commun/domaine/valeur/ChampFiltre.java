package ca.vinaitsolution.vinamedic.commun.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Filtre à valeurs multiples d'une liste (EF-04, VM-26) : nom du paramètre, forme fermée de chaque valeur et codes d'erreur. Au plus
 * {@value #VALEURS_MAXIMUM} valeurs ; une saisie vide est ignorée ; chaque refus est ajouté aux erreurs de la demande, sous le nom du
 * paramètre, pour que toutes soient rapportées en une fois.
 */
public record ChampFiltre(String nom, Pattern forme, String codeForme, String codeTropDeValeurs) {

    public static final int VALEURS_MAXIMUM = 50;
    /** Forme d'un identifiant (UUID textuel), commune aux filtres par unité. */
    public static final Pattern FORME_UUID = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    public ChampFiltre {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(forme, "forme");
        Objects.requireNonNull(codeForme, "codeForme");
        Objects.requireNonNull(codeTropDeValeurs, "codeTropDeValeurs");
    }

    /** Saisies non vides, sans espaces autour. */
    public static Set<String> nonVides(Set<String> saisies) {
        Set<String> valeurs = new HashSet<>();
        saisies.stream().map(String::strip).filter(valeur -> !valeur.isEmpty()).forEach(valeurs::add);
        return valeurs;
    }

    /** Vérifie le nombre et la forme de valeurs déjà lues. */
    public void verifier(Set<String> valeurs, List<ErreurChamp> erreurs) {
        borner(valeurs, erreurs);
        if (!valeurs.stream().allMatch(this::estDeForme)) {
            erreurs.add(new ErreurChamp(nom, codeForme));
        }
    }

    /** Vérifie seulement le nombre de valeurs (valeurs typées, déjà lues). */
    public void borner(Set<?> valeurs, List<ErreurChamp> erreurs) {
        if (valeurs.size() > VALEURS_MAXIMUM) {
            erreurs.add(new ErreurChamp(nom, codeTropDeValeurs));
        }
    }

    /** Lit chaque saisie non vide de la forme attendue ; une saisie hors forme ou que la lecture rejette est refusée. */
    public <T> Set<T> lire(Set<String> saisies, Function<String, Optional<T>> lecture, List<ErreurChamp> erreurs) {
        Set<T> lues = new HashSet<>();
        boolean estRefuse = false;
        for (String saisie : nonVides(saisies)) {
            Optional<T> lue = estDeForme(saisie) ? lecture.apply(saisie) : Optional.empty();
            lue.ifPresent(lues::add);
            estRefuse = estRefuse || lue.isEmpty();
        }
        if (estRefuse) {
            erreurs.add(new ErreurChamp(nom, codeForme));
        }
        return lues;
    }

    public boolean estDeForme(String valeur) {
        return forme.matcher(valeur).matches();
    }
}
