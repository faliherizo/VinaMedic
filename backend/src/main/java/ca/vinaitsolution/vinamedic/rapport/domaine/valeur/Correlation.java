package ca.vinaitsolution.vinamedic.rapport.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Coefficient de corrélation de Pearson (ADR 0056) sur les points complets, arrondi à deux décimales, toujours accompagné de son
 * nombre de points ; absent sous {@link #POINTS_MINIMAUX} points ou si l'une des deux mesures ne varie pas. Une corrélation n'est
 * pas une causalité.
 */
public record Correlation(Optional<BigDecimal> coefficient, int points) {

    public static final int POINTS_MINIMAUX = 3;

    public Correlation {
        Objects.requireNonNull(coefficient, "coefficient");
    }

    public static Correlation de(List<PointCorrelation> points) {
        int n = points.size();
        if (n < POINTS_MINIMAUX) {
            return new Correlation(Optional.empty(), n);
        }
        double moyenneX = points.stream().mapToDouble(PointCorrelation::x).average().orElseThrow();
        double moyenneY = points.stream().mapToDouble(PointCorrelation::y).average().orElseThrow();
        double covariance = points.stream().mapToDouble(point -> (point.x() - moyenneX) * (point.y() - moyenneY)).sum();
        double varianceX = points.stream().mapToDouble(point -> Math.pow(point.x() - moyenneX, 2)).sum();
        double varianceY = points.stream().mapToDouble(point -> Math.pow(point.y() - moyenneY, 2)).sum();
        if (varianceX == 0 || varianceY == 0) {
            return new Correlation(Optional.empty(), n);
        }
        double r = covariance / Math.sqrt(varianceX * varianceY);
        return new Correlation(Optional.of(BigDecimal.valueOf(r).setScale(2, RoundingMode.HALF_UP)), n);
    }
}
