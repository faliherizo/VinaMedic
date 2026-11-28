package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Conversion d'unités du tenant : quantité cible = quantité source × facteur. */
public record ConversionUniteVue(UUID id, String uniteSource, String uniteCible, BigDecimal facteur) {
}
