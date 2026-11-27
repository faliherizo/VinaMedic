package ca.vinaitsolution.vinamedic.organisation.infrastructure;

import ca.vinaitsolution.vinamedic.organisation.domaine.port.ParametresOrganisationRepository;
import ca.vinaitsolution.vinamedic.organisation.doublure.ParametresOrganisationContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class ParametresOrganisationAdaptateurTest extends IntegrationPostgres implements ParametresOrganisationContrat {

    @Autowired
    private ParametresOrganisationRepository parametres;

    @Override
    public ParametresOrganisationRepository parametres() {
        return parametres;
    }
}
