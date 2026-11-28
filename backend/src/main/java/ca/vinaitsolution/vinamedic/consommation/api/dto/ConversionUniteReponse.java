package ca.vinaitsolution.vinamedic.consommation.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Conversion d'unités : quantité cible = quantité source × facteur. */
public record ConversionUniteReponse(UUID id, String uniteSource, String uniteCible, BigDecimal facteur) {
}
