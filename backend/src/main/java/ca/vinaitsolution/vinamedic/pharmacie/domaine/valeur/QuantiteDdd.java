package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;

/**
 * Quantité d'une dose définie journalière : strictement positive, au plus 1 000 000, au plus 4 décimales (colonne
 * {@code NUMERIC(11,4)}). Normalisée sans zéros de fin, pour que 14 et 14.0 soient la même quantité.
 */
public record QuantiteDdd(BigDecimal valeur) {

    static final String INVALIDE = "pharmacie.ddd.quantite-invalide";
    static final BigDecimal MAXIMUM = BigDecimal.valueOf(1_000_000);
    static final int DECIMALES = 4;

    public QuantiteDdd {
        if (valeur == null || valeur.signum() <= 0 || valeur.compareTo(MAXIMUM) > 0
                || valeur.stripTrailingZeros().scale() > DECIMALES) {
            throw ValidationEchouee.surLeChamp("quantite", INVALIDE);
        }
        valeur = normaliser(valeur);
    }

    /** Sans zéros de fin, mais jamais en notation scientifique : 100 reste 100 (et non 1E+2) pour l'affichage. */
    private static BigDecimal normaliser(BigDecimal quantite) {
        BigDecimal reduite = quantite.stripTrailingZeros();
        return reduite.scale() < 0 ? reduite.setScale(0) : reduite;
    }
}
