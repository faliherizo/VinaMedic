package ca.vinaitsolution.vinamedic.organisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.organisation.application.port.CataloguesReferentiel;
import ca.vinaitsolution.vinamedic.organisation.application.requete.LireParametresOrganisationRequete;
import ca.vinaitsolution.vinamedic.organisation.application.vue.CatalogueDisponibleVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.ParametresOrganisationVue;
import ca.vinaitsolution.vinamedic.organisation.domaine.port.ParametresOrganisationRepository;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.CatalogueTypesId;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** Paramètres du tenant et catalogues proposés au choix (référentiel borné : les catalogues du tenant, ≤ 200). */
public class LireParametresOrganisationGestionnaire {

    private final ParametresOrganisationRepository parametres;
    private final CataloguesReferentiel catalogues;

    public LireParametresOrganisationGestionnaire(ParametresOrganisationRepository parametres,
                                                  CataloguesReferentiel catalogues) {
        this.parametres = parametres;
        this.catalogues = catalogues;
    }

    @ReferentielBorne
    public ParametresOrganisationVue traiter(LireParametresOrganisationRequete requete) {
        Optional<CatalogueTypesId> designe = parametres.charger(requete.locataire()).catalogueTypes();
        List<CatalogueDisponibleVue> proposes = catalogues.catalogues(requete.locataire());
        return new ParametresOrganisationVue(designe.map(CatalogueTypesId::valeur), avecLeDesigne(requete, designe, proposes));
    }

    /** Le catalogue désigné figure toujours parmi les choix, même au-delà de la borne de la liste. */
    private List<CatalogueDisponibleVue> avecLeDesigne(LireParametresOrganisationRequete requete,
                                                      Optional<CatalogueTypesId> designe,
                                                      List<CatalogueDisponibleVue> proposes) {
        Optional<CatalogueDisponibleVue> absent = designe
                .filter(id -> proposes.stream().noneMatch(catalogue -> catalogue.id().equals(id.valeur())))
                .flatMap(id -> catalogues.catalogue(requete.locataire(), id));
        return absent.map(catalogue -> Stream.concat(proposes.stream(), Stream.of(catalogue)).toList()).orElse(proposes);
    }
}
