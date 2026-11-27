package ca.vinaitsolution.vinamedic.organisation.doublure;

import ca.vinaitsolution.vinamedic.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinamedic.organisation.domaine.port.UniteRepository;

class InstallationRepositoryMemoireTest implements InstallationRepositoryContrat {

    private final InstallationRepositoryMemoire memoire = new InstallationRepositoryMemoire();

    @Override
    public InstallationRepository installations() {
        return memoire;
    }

    @Override
    public UniteRepository unites() {
        return memoire;
    }
}
