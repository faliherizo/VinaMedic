package ca.vinaitsolution.vinamedic.locataire.doublure;

import ca.vinaitsolution.vinamedic.locataire.domaine.port.LocataireRepository;

class LocataireRepositoryMemoireTest implements LocataireRepositoryContrat {

    private final LocataireRepositoryMemoire memoire = new LocataireRepositoryMemoire();

    @Override
    public LocataireRepository locataires() {
        return memoire;
    }
}
