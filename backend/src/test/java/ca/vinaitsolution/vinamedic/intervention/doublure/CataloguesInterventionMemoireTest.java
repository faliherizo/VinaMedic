package ca.vinaitsolution.vinamedic.intervention.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.CataloguesIntervention;

/** Contrat de {@code CataloguesIntervention} contre la doublure. */
class CataloguesInterventionMemoireTest implements CataloguesInterventionContrat {

    private final VoisinsIntervention.Catalogues catalogues = new VoisinsIntervention.Catalogues();

    @Override
    public CataloguesIntervention catalogues() {
        return catalogues;
    }

    @Override
    public void designer(LocataireId locataire) {
        catalogues.designer(locataire);
    }
}
