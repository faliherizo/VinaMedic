package ca.vinaitsolution.vinamedic.parcours.infrastructure;

import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.doublure.SejourRepositoryContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des séjours contre Spring Data JPA / Hibernate et PostgreSQL réel (ADR 0009). */
class SejourRepositoryAdaptateurTest extends IntegrationPostgres implements SejourRepositoryContrat {

    @Autowired
    private SejourRepository sejours;

    @Override
    public SejourRepository sejours() {
        return sejours;
    }
}
