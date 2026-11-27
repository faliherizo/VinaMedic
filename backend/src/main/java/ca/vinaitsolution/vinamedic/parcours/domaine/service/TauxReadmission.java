package ca.vinaitsolution.vinamedic.parcours.domaine.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Taux de réadmission (ST-18, H-3) : séjours index suivis d'une réadmission ÷ séjours index, en pourcentage à deux décimales. Sans séjour
 * index, le taux est absent : un 0 laisserait croire qu'aucun patient n'est revenu alors qu'aucun n'est sorti.
 */
public final class TauxReadmission {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    private TauxReadmission() {
    }

    public static Optional<BigDecimal> pourcentage(long sejoursIndex, long readmissions) {
        if (sejoursIndex <= 0) {
            return Optional.empty();
        }
        return Optional.of(BigDecimal.valueOf(readmissions).multiply(CENT).divide(BigDecimal.valueOf(sejoursIndex), 2, RoundingMode.HALF_UP));
    }
}
