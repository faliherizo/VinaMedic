package ca.vinaitsolution.vinamedic.patient.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.patient.application.commande.gestionnaire.CreerPatientGestionnaire;
import ca.vinaitsolution.vinamedic.patient.application.port.ChiffrementIdentifiants;
import ca.vinaitsolution.vinamedic.patient.application.port.IdentifiantProtegeLecture;
import ca.vinaitsolution.vinamedic.patient.application.port.InstallationsPatient;
import ca.vinaitsolution.vinamedic.patient.application.port.PatientLecture;
import ca.vinaitsolution.vinamedic.patient.application.port.TypesIdentifiantPatient;
import ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire.ConsulterPatientGestionnaire;
import ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire.DemasquerIdentifiantGestionnaire;
import ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire.LireParametresPatientGestionnaire;
import ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire.RechercherPatientsGestionnaire;
import ca.vinaitsolution.vinamedic.patient.application.validator.CreerPatientValidator;
import ca.vinaitsolution.vinamedic.patient.application.validator.SexeValidator;
import ca.vinaitsolution.vinamedic.patient.domaine.port.PatientRepository;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.patient.infrastructure.publication.adaptateur.DonneesDeclarationPatientAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Câblage du module patient : seule cette classe choisit les implémentations des ports. */
@Configuration
public class ConfigurationPatient {

    @Bean
    SexeValidator sexeValidator(DesignationsCatalogues designations, ValeursCatalogue catalogues) {
        return new SexeValidator(designations, catalogues);
    }

    @Bean
    CreerPatientValidator creerPatientValidator(TypesIdentifiantPatient types, InstallationsPatient installations,
                                                Horloge horloge, SexeValidator sexes) {
        return new CreerPatientValidator(types, installations, horloge, sexes);
    }

    @Bean
    LireParametresPatientGestionnaire lireParametresPatientGestionnaire(DesignationsCatalogues designations,
                                                                        ValeursCatalogue catalogues) {
        return new LireParametresPatientGestionnaire(designations, catalogues);
    }

    @Bean
    CreerPatientGestionnaire creerPatientGestionnaire(CreerPatientValidator validator,
                                                      ChiffrementIdentifiants chiffrement,
                                                      PatientRepository patients, GenerateurIdentifiant generateur) {
        return new CreerPatientGestionnaire(validator, chiffrement, patients, generateur);
    }

    @Bean
    ConsulterPatientGestionnaire consulterPatientGestionnaire(PatientLecture patients) {
        return new ConsulterPatientGestionnaire(patients);
    }

    @Bean
    RechercherPatientsGestionnaire rechercherPatientsGestionnaire(PatientLecture patients,
                                                                  TypesIdentifiantPatient types,
                                                                  ChiffrementIdentifiants chiffrement) {
        return new RechercherPatientsGestionnaire(patients, types, chiffrement);
    }

    @Bean
    DemasquerIdentifiantGestionnaire demasquerIdentifiantGestionnaire(IdentifiantProtegeLecture identifiants,
                                                                      TypesIdentifiantPatient types,
                                                                      ChiffrementIdentifiants chiffrement,
                                                                      PublicateurEvenements evenements) {
        return new DemasquerIdentifiantGestionnaire(identifiants, types, chiffrement, evenements);
    }

    @Bean
    DonneesDeclarationPatientAdaptateur.Referentiel referentielDeclaration(DesignationsCatalogues designations, ValeursCatalogue valeurs) {
        return new DonneesDeclarationPatientAdaptateur.Referentiel(designations, valeurs);
    }
}
