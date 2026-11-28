package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;

/**
 * Facteur d'une conversion d'unités : quantité cible = quantité source × facteur. Strictement positif, au plus 10¹², au plus
 * 12 décimales (colonne {@code NUMERIC(24,12)}).
 */
public record FacteurConversion(BigDecimal valeur) {

    static final String INVALIDE = "consommation.conversion.facteur-invalide";
    static final BigDecimal MAXIMUM = BigDecimal.TEN.pow(12);
    static final int DECIMALES = 12;

    public FacteurConversion {
        if (valeur == null || valeur.signum() <= 0 || valeur.compareTo(MAXIMUM) > 0
                || valeur.stripTrailingZeros().scale() > DECIMALES) {
            throw ValidationEchouee.surLeChamp("facteur", INVALIDE);
        }
        BigDecimal reduite = valeur.stripTrailingZeros();
        valeur = reduite.scale() < 0 ? reduite.setScale(0) : reduite;
    }
}
