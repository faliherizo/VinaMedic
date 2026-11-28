package ca.vinaitsolution.vinamedic.consommation.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.consommation.application.vue.ConversionUniteVue;
import ca.vinaitsolution.vinamedic.consommation.domaine.entite.ConversionUnite;
import ca.vinaitsolution.vinamedic.consommation.infrastructure.persistance.jpa.ConversionUniteJpa;

/** Conversion du domaine ↔ ligne JPA ↔ vue de lecture. */
public final class ConversionPersistanceMappeur {

    private ConversionPersistanceMappeur() {
    }

    public static ConversionUniteJpa ligne(ConversionUnite conversion) {
        return new ConversionUniteJpa(conversion);
    }

    public static ConversionUniteVue vue(ConversionUniteJpa ligne) {
        return new ConversionUniteVue(ligne.id(), ligne.uniteSource(), ligne.uniteCible(), ligne.facteur().stripTrailingZeros());
    }
}
