package ca.vinaitsolution.vinamedic.parcours.infrastructure;

import ca.vinaitsolution.vinamedic.parcours.application.port.VentilationSejours;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.doublure.VentilationSejoursContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat de la ventilation des séjours contre l'adaptateur JdbcClient et PostgreSQL réel, sous RLS (ST-16 b, ADR 0027). */
class VentilationSejoursAdaptateurTest extends IntegrationPostgres implements VentilationSejoursContrat {

    @Autowired
    private SejourRepository sejours;

    @Autowired
    private VentilationSejours ventilation;

    @Override
    public SejourRepository sejours() {
        return sejours;
    }

    @Override
    public VentilationSejours ventilation() {
        return ventilation;
    }
}
