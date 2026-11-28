package ca.vinaitsolution.vinamedic.consommation.api.dto;

import java.math.BigDecimal;

/** DDD (numérateur au centième), DOT, LOT, indicateurs pour 1 000 jours-présence (null si aucun jour-présence). */
public record IndicateursConsommationReponse(BigDecimal ddd, long dot, long lot, BigDecimal dddPour1000, BigDecimal dotPour1000,
                                             BigDecimal lotPour1000, long administrations, long administrationsSansDdd) {
}
