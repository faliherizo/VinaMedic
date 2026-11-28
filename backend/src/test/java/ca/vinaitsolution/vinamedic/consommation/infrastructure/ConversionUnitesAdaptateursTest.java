package ca.vinaitsolution.vinamedic.consommation.infrastructure;

import ca.vinaitsolution.vinamedic.consommation.application.port.ConversionUniteLecture;
import ca.vinaitsolution.vinamedic.consommation.domaine.port.ConversionUniteRepository;
import ca.vinaitsolution.vinamedic.consommation.doublure.ConversionUnitesContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des conversions d'unités contre Spring Data JPA et PostgreSQL réel, rôle applicatif soumis à la RLS. */
class ConversionUnitesAdaptateursTest extends IntegrationPostgres implements ConversionUnitesContrat {

    @Autowired
    private ConversionUniteRepository conversions;

    @Autowired
    private ConversionUniteLecture lecture;

    @Override
    public ConversionUniteRepository conversions() {
        return conversions;
    }

    @Override
    public ConversionUniteLecture lecture() {
        return lecture;
    }
}
