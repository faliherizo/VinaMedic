package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.RecevoirAdministrationGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.TraductionAdministrationGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.ListerAdministrationsPatientGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AdministrationRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Câblage des administrations reçues (VM-04) : réception, traduction des codes source, lecture de l'écran. */
@Configuration
public class ConfigurationAdministrations {

    @Bean
    TraductionAdministrationGestionnaire traductionAdministrationGestionnaire(ParametresPharmacieRepository parametres,
            DesignationsCatalogues designations, ValeursCatalogue catalogues, ReferentielAntimicrobiens antimicrobiens) {
        return new TraductionAdministrationGestionnaire(parametres,
                new TraductionAdministrationGestionnaire.Referentiels(designations, catalogues, antimicrobiens));
    }

    @Bean
    RecevoirAdministrationGestionnaire recevoirAdministrationGestionnaire(AdministrationRepository administrations,
            TraductionAdministrationGestionnaire traduction, RecevoirAdministrationGestionnaire.Outils outils) {
        return new RecevoirAdministrationGestionnaire(administrations, traduction, outils);
    }

    @Bean
    RecevoirAdministrationGestionnaire.Outils outilsReceptionAdministration(GenerateurIdentifiant generateur, Horloge horloge,
                                                                           PublicateurEvenements publicateur) {
        return new RecevoirAdministrationGestionnaire.Outils(generateur, horloge, publicateur);
    }

    @Bean
    ListerAdministrationsPatientGestionnaire listerAdministrationsPatientGestionnaire(AdministrationLecture lecture,
                                                                                      RepertoirePatients patients) {
        return new ListerAdministrationsPatientGestionnaire(lecture, patients);
    }
}
