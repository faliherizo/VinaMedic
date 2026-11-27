package ca.vinaitsolution.vinamedic.organisation.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.organisation.application.commande.gestionnaire.CreerInstallationGestionnaire;
import ca.vinaitsolution.vinamedic.organisation.application.commande.gestionnaire.CreerUniteGestionnaire;
import ca.vinaitsolution.vinamedic.organisation.application.commande.gestionnaire.FermerInstallationGestionnaire;
import ca.vinaitsolution.vinamedic.organisation.application.port.InstallationLecture;
import ca.vinaitsolution.vinamedic.organisation.application.commande.gestionnaire.DesignerCatalogueTypesGestionnaire;
import ca.vinaitsolution.vinamedic.organisation.application.port.CataloguesReferentiel;
import ca.vinaitsolution.vinamedic.organisation.application.port.TypesInstallation;
import ca.vinaitsolution.vinamedic.organisation.application.requete.gestionnaire.LireParametresOrganisationGestionnaire;
import ca.vinaitsolution.vinamedic.organisation.domaine.port.ParametresOrganisationRepository;
import ca.vinaitsolution.vinamedic.organisation.application.requete.gestionnaire.ListerTypesInstallationGestionnaire;
import ca.vinaitsolution.vinamedic.organisation.application.requete.gestionnaire.ListerInstallationsGestionnaire;
import ca.vinaitsolution.vinamedic.organisation.application.requete.gestionnaire.ListerUnitesGestionnaire;
import ca.vinaitsolution.vinamedic.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinamedic.organisation.domaine.port.UniteRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationOrganisation {

    @Bean
    CreerInstallationGestionnaire creerInstallationGestionnaire(InstallationRepository installations,
                                                                GenerateurIdentifiant generateur, Horloge horloge,
                                                                TypesInstallation types) {
        return new CreerInstallationGestionnaire(installations, generateur, horloge, types);
    }

    @Bean
    ListerTypesInstallationGestionnaire listerTypesInstallationGestionnaire(TypesInstallation types) {
        return new ListerTypesInstallationGestionnaire(types);
    }

    @Bean
    LireParametresOrganisationGestionnaire lireParametresOrganisationGestionnaire(
            ParametresOrganisationRepository parametres, CataloguesReferentiel catalogues) {
        return new LireParametresOrganisationGestionnaire(parametres, catalogues);
    }

    @Bean
    DesignerCatalogueTypesGestionnaire designerCatalogueTypesGestionnaire(ParametresOrganisationRepository parametres,
                                                                          CataloguesReferentiel catalogues) {
        return new DesignerCatalogueTypesGestionnaire(parametres, catalogues);
    }

    @Bean
    FermerInstallationGestionnaire fermerInstallationGestionnaire(InstallationRepository installations,
                                                                  PorteeUtilisateur portee) {
        return new FermerInstallationGestionnaire(installations, portee);
    }

    @Bean
    CreerUniteGestionnaire creerUniteGestionnaire(InstallationRepository installations, UniteRepository unites,
                                                  GenerateurIdentifiant generateur, PorteeUtilisateur portee) {
        return new CreerUniteGestionnaire(installations, unites, generateur, portee);
    }

    @Bean
    ListerInstallationsGestionnaire listerInstallationsGestionnaire(InstallationLecture installations, Horloge horloge,
                                                                    PorteeUtilisateur portee) {
        return new ListerInstallationsGestionnaire(installations, horloge, portee);
    }

    @Bean
    ListerUnitesGestionnaire listerUnitesGestionnaire(InstallationLecture installations, Horloge horloge,
                                                      PorteeUtilisateur portee) {
        return new ListerUnitesGestionnaire(installations, horloge, portee);
    }
}
