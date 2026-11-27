package ca.vinaitsolution.vinamedic.parcours.infrastructure;

import ca.vinaitsolution.vinamedic.parcours.application.port.MesureReadmissions;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.doublure.MesureReadmissionsContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des réadmissions contre l'adaptateur JdbcClient et PostgreSQL réel, sous RLS. */
class MesureReadmissionsAdaptateurTest extends IntegrationPostgres implements MesureReadmissionsContrat {

    @Autowired
    private SejourRepository sejours;

    @Autowired
    private MesureReadmissions mesure;

    @Override
    public SejourRepository sejours() {
        return sejours;
    }

    @Override
    public MesureReadmissions mesure() {
        return mesure;
    }
}
