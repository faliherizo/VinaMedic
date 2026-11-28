package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Une molécule reçue dans une fenêtre (EF-26) : jours de traitement (DOT), administrations, DDD au centième (absentes si aucune
 * administration n'est calculable), administrations sans DDD, premier et dernier jour, voies.
 */
public record MoleculeFenetre(String molecule, long jours, long administrations, Optional<BigDecimal> ddd,
                              long administrationsSansDdd, Jours etendue, SortedSet<String> voies) {

    public MoleculeFenetre {
        Objects.requireNonNull(molecule, "molecule");
        Objects.requireNonNull(ddd, "ddd");
        Objects.requireNonNull(etendue, "etendue");
        voies = new TreeSet<>(voies);
    }

    @Override
    public SortedSet<String> voies() {
        return new TreeSet<>(voies);
    }
}
