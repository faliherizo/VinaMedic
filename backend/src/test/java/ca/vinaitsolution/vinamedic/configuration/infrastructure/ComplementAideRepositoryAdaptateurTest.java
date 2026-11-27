package ca.vinaitsolution.vinamedic.configuration.infrastructure;

import ca.vinaitsolution.vinamedic.configuration.domaine.port.ComplementAideRepository;
import ca.vinaitsolution.vinamedic.configuration.doublure.ComplementAideRepositoryContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des compléments d'aide contre Spring Data JPA et PostgreSQL réel (RLS forcée, blocs en JSONB). */
class ComplementAideRepositoryAdaptateurTest extends IntegrationPostgres implements ComplementAideRepositoryContrat {

    @Autowired
    private ComplementAideRepository complements;

    @Override
    public ComplementAideRepository complements() {
        return complements;
    }
}
