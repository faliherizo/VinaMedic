package ca.vinaitsolution.vinamedic.parcours.infrastructure;

import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursPatient;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.doublure.SejoursPatientContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du port publié des séjours de la ligne du temps contre Spring Data JPA et PostgreSQL réel (RLS forcée). */
class SejoursPatientAdaptateurTest extends IntegrationPostgres implements SejoursPatientContrat {

    @Autowired
    private SejourRepository sejours;

    @Autowired
    private SejoursPatient port;

    @Override
    public SejourRepository sejours() {
        return sejours;
    }

    @Override
    public SejoursPatient port() {
        return port;
    }
}
