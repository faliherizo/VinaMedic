package ca.vinaitsolution.vinamedic.organisation.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.port.CataloguesReferentiel;
import ca.vinaitsolution.vinamedic.organisation.application.port.TypesInstallation;
import ca.vinaitsolution.vinamedic.organisation.application.vue.TypeInstallationVue;
import ca.vinaitsolution.vinamedic.organisation.domaine.port.ParametresOrganisationRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Types d'installation = valeurs du catalogue que le tenant a désigné dans ses paramètres (MT-04) ; aucun nom de catalogue
 * n'est connu du logiciel. Sans désignation, aucun type n'est proposé.
 */
@Component
public class TypesInstallationAdaptateur implements TypesInstallation {

    private final ParametresOrganisationRepository parametres;
    private final CataloguesReferentiel catalogues;

    public TypesInstallationAdaptateur(ParametresOrganisationRepository parametres, CataloguesReferentiel catalogues) {
        this.parametres = parametres;
        this.catalogues = catalogues;
    }

    @Override
    @ReferentielBorne
    public List<TypeInstallationVue> types(LocataireId locataire) {
        return parametres.charger(locataire).catalogueTypes()
                .map(catalogue -> catalogues.valeurs(locataire, catalogue))
                .orElse(List.of());
    }
}
