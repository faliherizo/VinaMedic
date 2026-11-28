package ca.vinaitsolution.vinamedic.integration.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.ChangerEtatConnecteurGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.ChargerLotMigrationGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.CreerConnecteurGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.JournalMessagesGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RapprochementPatientGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RecevoirMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementAdtGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementOruGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.port.IntegrationLecture;
import ca.vinaitsolution.vinamedic.integration.application.port.LotMigrationLecture;
import ca.vinaitsolution.vinamedic.integration.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.integration.application.requete.gestionnaire.ListerConnecteursGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.requete.gestionnaire.ListerExceptionsGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.requete.gestionnaire.ListerLotsMigrationGestionnaire;
import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.LotMigrationRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ReceptionResultats;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ReceptionAntibiogrammes;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.parcours.application.port.EnregistrementParcours;
import ca.vinaitsolution.vinamedic.parcours.application.port.RepertoireSejours;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.referentiel.application.port.TypeIdentifiantLecture;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationIntegration {

    @Bean
    CreerConnecteurGestionnaire creerConnecteurGestionnaire(ConnecteurRepository connecteurs,
                                                            RepertoireInstallations installations,
                                                            TypeIdentifiantLecture types,
                                                            GenerateurIdentifiant generateur) {
        return new CreerConnecteurGestionnaire(connecteurs, installations, types, generateur);
    }

    @Bean
    ChangerEtatConnecteurGestionnaire changerEtatConnecteurGestionnaire(ConnecteurRepository connecteurs) {
        return new ChangerEtatConnecteurGestionnaire(connecteurs);
    }

    @Bean
    JournalMessagesGestionnaire journalMessagesGestionnaire(MessageRepository messages, GenerateurIdentifiant generateur,
                                                            Horloge horloge, PublicateurEvenements publicateur) {
        return new JournalMessagesGestionnaire(messages, generateur, horloge, publicateur);
    }

    @Bean
    RapprochementPatientGestionnaire rapprochementPatientGestionnaire(RepertoirePatients patients) {
        return new RapprochementPatientGestionnaire(patients);
    }

    @Bean
    TraitementAdtGestionnaire traitementAdtGestionnaire(RepertoireInstallations installations,
                                                        RapprochementPatientGestionnaire rapprochement,
                                                        EnregistrementParcours parcours) {
        return new TraitementAdtGestionnaire(installations, rapprochement, parcours);
    }

    @Bean
    TraitementOruGestionnaire traitementOruGestionnaire(RapprochementPatientGestionnaire rapprochement,
                                                        RepertoireSejours sejours, ReceptionResultats resultats,
                                                        ReceptionAntibiogrammes antibiogrammes) {
        return new TraitementOruGestionnaire(rapprochement, sejours, resultats, antibiogrammes);
    }

    @Bean
    TraitementMessageGestionnaire traitementMessageGestionnaire(TraitementAdtGestionnaire adt,
                                                                TraitementOruGestionnaire oru) {
        return new TraitementMessageGestionnaire(adt, oru);
    }

    @Bean
    RecevoirMessageGestionnaire recevoirMessageGestionnaire(ConnecteurRepository connecteurs,
                                                            JournalMessagesGestionnaire journal,
                                                            TraitementMessageGestionnaire traitement,
                                                            UniteDeTravail uniteDeTravail) {
        return new RecevoirMessageGestionnaire(connecteurs, journal, traitement, uniteDeTravail);
    }

    @Bean
    ChargerLotMigrationGestionnaire chargerLotMigrationGestionnaire(ConnecteurRepository connecteurs, RecevoirMessageGestionnaire reception,
                                                                    LotMigrationRepository lots, ChargerLotMigrationGestionnaire.Outils outils) {
        return new ChargerLotMigrationGestionnaire(connecteurs, reception, lots, outils);
    }

    @Bean
    ChargerLotMigrationGestionnaire.Outils outilsLotMigration(Horloge horloge, GenerateurIdentifiant generateur) {
        return new ChargerLotMigrationGestionnaire.Outils(horloge, generateur);
    }

    @Bean
    ListerLotsMigrationGestionnaire listerLotsMigrationGestionnaire(LotMigrationLecture lecture) {
        return new ListerLotsMigrationGestionnaire(lecture);
    }

    @Bean
    ListerConnecteursGestionnaire listerConnecteursGestionnaire(IntegrationLecture lecture) {
        return new ListerConnecteursGestionnaire(lecture);
    }

    @Bean
    ListerExceptionsGestionnaire listerExceptionsGestionnaire(IntegrationLecture lecture) {
        return new ListerExceptionsGestionnaire(lecture);
    }
}
