package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Pourcentage de sensibilité d'une case (R-6 de VM-14) : {@code S / (S + I + R) × 100}, arrondi au centième, demi vers le haut
 * ({@link RoundingMode#HALF_UP}) — 2/3 donne 66,67, 1/8 donne 12,50.
 */
public record PourcentageSensible(BigDecimal valeur) {

    private static final int DECIMALES = 2;
    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    public PourcentageSensible {
        Objects.requireNonNull(valeur, "valeur");
    }

    /** Vide si aucun isolat n'a été testé (division impossible). */
    public static Optional<PourcentageSensible> de(CompteInterpretations compte) {
        if (compte.testes() == 0) {
            return Optional.empty();
        }
        return Optional.of(new PourcentageSensible(BigDecimal.valueOf(compte.sensibles()).multiply(CENT)
                .divide(BigDecimal.valueOf(compte.testes()), DECIMALES, RoundingMode.HALF_UP)));
    }
}
