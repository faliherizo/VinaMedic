package ca.vinaitsolution.vinamedic.referentiel.infrastructure;

import ca.vinaitsolution.vinamedic.referentiel.doublure.TypeIdentifiantRepositoryContrat;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.TypeIdentifiantRepository;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Le même contrat que la doublure, contre PostgreSQL réel, rôle applicatif soumis à la RLS. */
class TypeIdentifiantRepositoryAdaptateurTest extends IntegrationPostgres implements TypeIdentifiantRepositoryContrat {

    @Autowired
    private TypeIdentifiantRepository repository;

    @Override
    public TypeIdentifiantRepository repository() {
        return repository;
    }
}
