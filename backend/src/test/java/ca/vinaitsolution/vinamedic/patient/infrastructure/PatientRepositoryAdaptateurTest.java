package ca.vinaitsolution.vinamedic.patient.infrastructure;

import ca.vinaitsolution.vinamedic.patient.domaine.port.PatientRepository;
import ca.vinaitsolution.vinamedic.patient.doublure.PatientRepositoryContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class PatientRepositoryAdaptateurTest extends IntegrationPostgres implements PatientRepositoryContrat {

    @Autowired
    private PatientRepository repository;

    @Override
    public PatientRepository repository() {
        return repository;
    }
}
