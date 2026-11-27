package ca.vinaitsolution.vinamedic.retention.infrastructure;

import ca.vinaitsolution.vinamedic.retention.application.port.PurgeLecture;
import ca.vinaitsolution.vinamedic.retention.domaine.port.RegistrePurgesRepository;
import ca.vinaitsolution.vinamedic.retention.doublure.RegistrePurgesContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du registre des purges contre Spring Data JPA et PostgreSQL (RLS forcée). */
class RegistrePurgesRepositoryAdaptateurTest extends IntegrationPostgres implements RegistrePurgesContrat {

    @Autowired
    private RegistrePurgesRepository registre;

    @Autowired
    private PurgeLecture lecture;

    @Override
    public RegistrePurgesRepository registre() {
        return registre;
    }

    @Override
    public PurgeLecture lecture() {
        return lecture;
    }
}
