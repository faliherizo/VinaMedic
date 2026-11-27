package ca.vinaitsolution.vinamedic.portabilite.infrastructure;

import ca.vinaitsolution.vinamedic.portabilite.application.port.ExportLecture;
import ca.vinaitsolution.vinamedic.portabilite.domaine.port.RegistreExportsRepository;
import ca.vinaitsolution.vinamedic.portabilite.doublure.RegistreExportsContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du registre des exports contre Spring Data JPA et PostgreSQL (RLS forcée). */
class RegistreExportsRepositoryAdaptateurTest extends IntegrationPostgres implements RegistreExportsContrat {

    @Autowired
    private RegistreExportsRepository registre;

    @Autowired
    private ExportLecture lecture;

    @Override
    public RegistreExportsRepository registre() {
        return registre;
    }

    @Override
    public ExportLecture lecture() {
        return lecture;
    }
}
