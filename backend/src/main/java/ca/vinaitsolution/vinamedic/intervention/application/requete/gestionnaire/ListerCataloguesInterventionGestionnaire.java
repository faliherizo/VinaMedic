package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.intervention.application.port.CataloguesIntervention;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerCataloguesInterventionRequete;
import ca.vinaitsolution.vinamedic.intervention.application.vue.CataloguesInterventionVue;

/** Types et résultats d'intervention du tenant (catalogues désignés, bornés). */
public class ListerCataloguesInterventionGestionnaire {

    private final CataloguesIntervention catalogues;

    public ListerCataloguesInterventionGestionnaire(CataloguesIntervention catalogues) {
        this.catalogues = catalogues;
    }

    @ReferentielBorne
    public CataloguesInterventionVue traiter(ListerCataloguesInterventionRequete requete) {
        return new CataloguesInterventionVue(catalogues.types(requete.locataire()), catalogues.resultats(requete.locataire()));
    }
}
