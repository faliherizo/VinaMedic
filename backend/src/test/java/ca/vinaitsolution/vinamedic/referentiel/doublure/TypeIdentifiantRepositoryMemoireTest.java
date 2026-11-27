package ca.vinaitsolution.vinamedic.referentiel.doublure;

import ca.vinaitsolution.vinamedic.referentiel.domaine.port.TypeIdentifiantRepository;

class TypeIdentifiantRepositoryMemoireTest implements TypeIdentifiantRepositoryContrat {

    private final TypeIdentifiantRepositoryMemoire repository = new TypeIdentifiantRepositoryMemoire();

    @Override
    public TypeIdentifiantRepository repository() {
        return repository;
    }
}
