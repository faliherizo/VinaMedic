package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.math.BigDecimal;
import java.util.Optional;

/** DDD (numérateur au centième), DOT, LOT, indicateurs pour 1 000 jours-présence (absents si aucun jour), administrations. */
public record IndicateursConsommationVue(BigDecimal ddd, long dot, long lot, Optional<BigDecimal> dddPour1000,
                                         Optional<BigDecimal> dotPour1000, Optional<BigDecimal> lotPour1000, long administrations,
                                         long administrationsSansDdd) {
}
