package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Indicateur pour 1 000 jours-présence : numérateur × 1 000 ÷ jours-présence, arrondi au centième (demi supérieur) une seule
 * fois, à la fin. Dénominateur nul → aucun indicateur (jamais de division par zéro).
 */
public final class Taux {

    public static final int DECIMALES = 2;
    private static final BigDecimal MILLE = BigDecimal.valueOf(1000);

    private Taux() {
    }

    public static Optional<BigDecimal> pour1000(BigDecimal numerateur, long joursPresence) {
        if (joursPresence <= 0) {
            return Optional.empty();
        }
        return Optional.of(numerateur.multiply(MILLE).divide(BigDecimal.valueOf(joursPresence), DECIMALES,
                RoundingMode.HALF_UP));
    }

    /** Arrondi d'affichage d'un numérateur DDD (le taux, lui, est calculé sur la valeur exacte). */
    public static BigDecimal auCentieme(BigDecimal valeur) {
        return valeur.setScale(DECIMALES, RoundingMode.HALF_UP);
    }
}
