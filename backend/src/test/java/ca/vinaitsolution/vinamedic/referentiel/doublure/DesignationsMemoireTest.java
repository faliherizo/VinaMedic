package ca.vinaitsolution.vinamedic.referentiel.doublure;

import ca.vinaitsolution.vinamedic.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.DesignationCatalogueRepository;

class DesignationsMemoireTest implements DesignationsContrat {

    private final DesignationsMemoire designations = new DesignationsMemoire();
    private final CataloguesMemoire catalogues = new CataloguesMemoire();

    @Override
    public DesignationCatalogueRepository designations() {
        return designations;
    }

    @Override
    public CatalogueRepository catalogues() {
        return catalogues;
    }
}
