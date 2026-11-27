package ca.vinaitsolution.vinamedic.locataire.infrastructure;

import ca.vinaitsolution.vinamedic.locataire.domaine.port.LocataireRepository;
import ca.vinaitsolution.vinamedic.locataire.doublure.LocataireRepositoryContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class LocataireRepositoryAdaptateurTest extends IntegrationPostgres implements LocataireRepositoryContrat {

    @Autowired
    private LocataireRepository locataires;

    @Override
    public LocataireRepository locataires() {
        return locataires;
    }
}
