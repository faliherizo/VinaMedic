package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.laboratoire.application.commande.gestionnaire.DesignerParametresLaboratoireGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.commande.gestionnaire.RecevoirResultatGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.commande.gestionnaire.TraductionResultatGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.LaboratoireLecture;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.LectureEvenements;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.gestionnaire.CompterEvenementsGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.gestionnaire.LireParametresLaboratoireGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.gestionnaire.ListerResultatsGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ParametresLaboratoireRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationLaboratoire {

    @Bean
    CompterEvenementsGestionnaire compterEvenementsGestionnaire(LectureEvenements lecture, PresencesUnites presences,
                                                                RepertoireInstallations repertoire) {
        return new CompterEvenementsGestionnaire(lecture, presences, repertoire);
    }

    @Bean
    TraductionResultatGestionnaire traductionResultatGestionnaire(ParametresLaboratoireRepository parametres,
                                                                  ValeursCatalogue catalogues,
                                                                  DesignationsCatalogues designations) {
        return new TraductionResultatGestionnaire(parametres, catalogues, designations);
    }

    @Bean
    RecevoirResultatGestionnaire.Services servicesReceptionResultat(GenerateurIdentifiant generateur, Horloge horloge,
                                                                     PublicateurEvenements publicateur) {
        return new RecevoirResultatGestionnaire.Services(generateur, horloge, publicateur);
    }

    @Bean
    RecevoirResultatGestionnaire recevoirResultatGestionnaire(ResultatRepository resultats,
                                                              TraductionResultatGestionnaire traduction,
                                                              RecevoirResultatGestionnaire.Services services) {
        return new RecevoirResultatGestionnaire(resultats, traduction, services);
    }

    @Bean
    DesignerParametresLaboratoireGestionnaire designerParametresLaboratoireGestionnaire(
            ParametresLaboratoireRepository parametres, ValeursCatalogue catalogues) {
        return new DesignerParametresLaboratoireGestionnaire(parametres, catalogues);
    }

    @Bean
    LireParametresLaboratoireGestionnaire lireParametresLaboratoireGestionnaire(ParametresLaboratoireRepository parametres,
                                                                                ValeursCatalogue catalogues) {
        return new LireParametresLaboratoireGestionnaire(parametres, catalogues);
    }

    @Bean
    ListerResultatsGestionnaire listerResultatsGestionnaire(LaboratoireLecture lecture, RepertoirePatients patients) {
        return new ListerResultatsGestionnaire(lecture, patients);
    }
}
