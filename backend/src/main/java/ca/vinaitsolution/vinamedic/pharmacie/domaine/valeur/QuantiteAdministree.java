package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;

/**
 * Quantité administrée (RXA-6) : strictement positive, au plus 9 999 999,9999, au plus 4 décimales (colonne
 * {@code NUMERIC(11,4)}) ; normalisée sans zéros de fin ni notation scientifique.
 */
public record QuantiteAdministree(BigDecimal valeur) {

    public static final String INVALIDE = "pharmacie.administration.quantite-invalide";
    static final BigDecimal MAXIMUM = new BigDecimal("9999999.9999");
    static final int DECIMALES = 4;

    public QuantiteAdministree {
        if (valeur == null || valeur.signum() <= 0 || valeur.compareTo(MAXIMUM) > 0
                || valeur.stripTrailingZeros().scale() > DECIMALES) {
            throw ValidationEchouee.surLeChamp("quantite", INVALIDE);
        }
        BigDecimal reduite = valeur.stripTrailingZeros();
        valeur = reduite.scale() < 0 ? reduite.setScale(0) : reduite;
    }
}
