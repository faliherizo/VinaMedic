package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * DDD (numérateur au centième), DOT et LOT d'une ligne, leurs indicateurs pour 1 000 jours-présence (absents si le dénominateur
 * est nul), le nombre d'administrations de la ligne et celles qui manquent au numérateur DDD.
 */
public record Indicateurs(BigDecimal ddd, long dot, long lot, Taux1000 pour1000, long administrations,
                          long administrationsSansDdd) {

    public Indicateurs {
        Objects.requireNonNull(ddd, "ddd");
        Objects.requireNonNull(pour1000, "pour1000");
    }

    /** Indicateurs pour 1 000 jours-présence. */
    public record Taux1000(Optional<BigDecimal> ddd, Optional<BigDecimal> dot, Optional<BigDecimal> lot) {

        public Taux1000 {
            Objects.requireNonNull(ddd, "ddd");
            Objects.requireNonNull(dot, "dot");
            Objects.requireNonNull(lot, "lot");
        }
    }
}
