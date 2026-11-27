package ca.vinaitsolution.vinamedic.referentiel.infrastructure;

import ca.vinaitsolution.vinamedic.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.ValeurCatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.doublure.CataloguesContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class CataloguesAdaptateurTest extends IntegrationPostgres implements CataloguesContrat {

    @Autowired
    private CatalogueRepository catalogues;

    @Autowired
    private ValeurCatalogueRepository valeurs;

    @Autowired
    private CorrespondanceRepository correspondances;

    @Override
    public CatalogueRepository catalogues() {
        return catalogues;
    }

    @Override
    public ValeurCatalogueRepository valeurs() {
        return valeurs;
    }

    @Override
    public CorrespondanceRepository correspondances() {
        return correspondances;
    }
}
