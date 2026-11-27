package ca.vinaitsolution.vinamedic.integration.infrastructure;

import ca.vinaitsolution.vinamedic.integration.application.port.LotMigrationLecture;
import ca.vinaitsolution.vinamedic.integration.domaine.port.LotMigrationRepository;
import ca.vinaitsolution.vinamedic.integration.doublure.LotMigrationContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des rapports de lots de migration contre PostgreSQL (RLS forcée, portée du tenant). */
class LotMigrationRepositoryAdaptateurTest extends IntegrationPostgres implements LotMigrationContrat {

    @Autowired
    private LotMigrationRepository lots;

    @Autowired
    private LotMigrationLecture lecture;

    @Override
    public LotMigrationRepository lots() {
        return lots;
    }

    @Override
    public LotMigrationLecture lecture() {
        return lecture;
    }
}
