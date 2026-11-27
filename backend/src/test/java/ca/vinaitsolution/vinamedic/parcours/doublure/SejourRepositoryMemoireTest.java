package ca.vinaitsolution.vinamedic.parcours.doublure;

import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;

class SejourRepositoryMemoireTest implements SejourRepositoryContrat {

    private final SejourRepositoryMemoire memoire = new SejourRepositoryMemoire();

    @Override
    public SejourRepository sejours() {
        return memoire;
    }
}
