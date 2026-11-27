package ca.vinaitsolution.vinamedic.referentiel.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.referentiel.application.port.CatalogueLecture;
import ca.vinaitsolution.vinamedic.referentiel.application.requete.ListerCataloguesRequete;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.CatalogueVue;

import java.util.List;

public class ListerCataloguesGestionnaire {

    private final CatalogueLecture lecture;

    public ListerCataloguesGestionnaire(CatalogueLecture lecture) {
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<CatalogueVue> traiter(ListerCataloguesRequete requete) {
        return lecture.catalogues(requete.locataire());
    }
}
