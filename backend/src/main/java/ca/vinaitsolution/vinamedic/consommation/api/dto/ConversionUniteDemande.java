package ca.vinaitsolution.vinamedic.consommation.api.dto;

import java.math.BigDecimal;

/** Conversion à définir : codes des unités source et cible du catalogue des unités, facteur strictement positif. */
public record ConversionUniteDemande(String uniteSource, String uniteCible, BigDecimal facteur) {
}
