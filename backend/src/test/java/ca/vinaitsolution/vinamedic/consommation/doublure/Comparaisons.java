package ca.vinaitsolution.vinamedic.consommation.doublure;

import org.assertj.core.api.recursive.comparison.RecursiveComparisonConfiguration;

import java.math.BigDecimal;

/** Comparaison récursive des vues lues : un décimal se compare par sa valeur (4.0000 vaut 4), jamais par son échelle. */
final class Comparaisons {

    static final RecursiveComparisonConfiguration DECIMAUX = RecursiveComparisonConfiguration.builder()
            .withComparatorForType(BigDecimal::compareTo, BigDecimal.class).build();

    private Comparaisons() {
    }
}
