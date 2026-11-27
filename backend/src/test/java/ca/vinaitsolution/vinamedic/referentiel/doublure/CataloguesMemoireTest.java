package ca.vinaitsolution.vinamedic.referentiel.doublure;

import ca.vinaitsolution.vinamedic.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.ValeurCatalogueRepository;

class CataloguesMemoireTest implements CataloguesContrat {

    private final CataloguesMemoire memoire = new CataloguesMemoire();

    @Override
    public CatalogueRepository catalogues() {
        return memoire;
    }

    @Override
    public ValeurCatalogueRepository valeurs() {
        return memoire;
    }

    @Override
    public CorrespondanceRepository correspondances() {
        return memoire;
    }
}
