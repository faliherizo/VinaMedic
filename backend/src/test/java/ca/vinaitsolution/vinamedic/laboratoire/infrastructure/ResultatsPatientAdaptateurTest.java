package ca.vinaitsolution.vinamedic.laboratoire.infrastructure;

import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.ResultatsPatientContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du port publié de la ligne du temps contre Spring Data JPA, la lecture SQL et PostgreSQL réel (RLS forcée). */
class ResultatsPatientAdaptateurTest extends IntegrationPostgres implements ResultatsPatientContrat {

    @Autowired
    private ResultatRepository resultats;

    @Autowired
    private ResultatsPatient port;

    @Override
    public ResultatRepository resultats() {
        return resultats;
    }

    @Override
    public ResultatsPatient port() {
        return port;
    }
}
