package ca.vinaitsolution.vinamedic.integration.doublure;

import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.QuarantaineRepository;

class IntegrationMemoireTest implements IntegrationRepositoryContrat {

    private final IntegrationMemoire memoire = new IntegrationMemoire();

    @Override
    public ConnecteurRepository connecteurs() {
        return memoire;
    }

    @Override
    public MessageRepository messages() {
        return memoire;
    }

    @Override
    public QuarantaineRepository quarantaine() {
        return memoire;
    }
}
