package ca.vinaitsolution.vinamedic.intervention.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.decision.application.port.TraitementAlertes;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.ConsignerInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.CorrigerInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.SuivreInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.port.CataloguesIntervention;
import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.LireInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.LireOptionsFiltresInterventionsGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerCataloguesInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerInterventionsGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.service.Ecritures;
import ca.vinaitsolution.vinamedic.intervention.application.service.Habillage;
import ca.vinaitsolution.vinamedic.intervention.application.service.LieuxDesUsagers;
import ca.vinaitsolution.vinamedic.intervention.application.service.UnitesAutorisees;
import ca.vinaitsolution.vinamedic.intervention.application.service.UsagersDesUnites;
import ca.vinaitsolution.vinamedic.intervention.application.validator.SaisieInterventionValidator;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.adaptateur.InterventionRepositoryAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.securite.ReglesAccesIntervention;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.transaction.adaptateur.UniteDeTravailInterventionAdaptateur;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Câblage du module intervention : seule cette classe choisit les implémentations (inversion des dépendances). */
@Configuration
public class ConfigurationIntervention {

    @Bean
    InterventionRepositoryAdaptateur.Outils outilsInterventions(PorteeLocataire portee, JdbcClient jdbc) {
        return new InterventionRepositoryAdaptateur.Outils(portee, jdbc);
    }

    @Bean
    UniteDeTravail uniteDeTravailIntervention(PlatformTransactionManager transactions) {
        return new UniteDeTravailInterventionAdaptateur(new TransactionTemplate(transactions));
    }

    @Bean
    SaisieInterventionValidator saisieInterventionValidator(CataloguesIntervention catalogues, RepertoirePatients patients) {
        return new SaisieInterventionValidator(catalogues, patients);
    }

    @Bean
    Ecritures ecrituresIntervention(InterventionRepository interventions, PublicateurEvenements publicateur, Horloge horloge,
                                    UniteDeTravail unite) {
        return new Ecritures(interventions, publicateur, horloge, unite);
    }

    @Bean
    Habillage habillageIntervention(CataloguesIntervention catalogues, AnnuaireAuteurs annuaire) {
        return new Habillage(catalogues, annuaire);
    }

    @Bean
    ConsignerInterventionGestionnaire consignerInterventionGestionnaire(SaisieInterventionValidator validateur, Ecritures ecritures,
                                                                        TraitementAlertes alertes, GenerateurIdentifiant generateur) {
        return new ConsignerInterventionGestionnaire(validateur, ecritures, alertes, generateur);
    }

    @Bean
    SuivreInterventionGestionnaire suivreInterventionGestionnaire(SaisieInterventionValidator validateur, Ecritures ecritures) {
        return new SuivreInterventionGestionnaire(validateur, ecritures);
    }

    @Bean
    CorrigerInterventionGestionnaire corrigerInterventionGestionnaire(SaisieInterventionValidator validateur, Ecritures ecritures) {
        return new CorrigerInterventionGestionnaire(validateur, ecritures);
    }

    /** Unités proposées et acceptées en filtre : celles des installations où la lecture des interventions vaut (MT-07). */
    @Bean
    UnitesAutorisees unitesAutoriseesInterventions(RepertoireInstallations structure, PorteeUtilisateur portee) {
        return new UnitesAutorisees(structure, portee, ReglesAccesIntervention.LIRE);
    }

    @Bean
    UsagersDesUnites usagersDesUnitesInterventions(SejoursEnCours sejours, ModulesInactifs modules,
                                                   UnitesAutorisees unitesAutoriseesInterventions) {
        return new UsagersDesUnites(sejours, modules, unitesAutoriseesInterventions);
    }

    /** Lieu des usagers d'une page d'interventions : séjours des installations où la lecture des interventions vaut (VM-27, MT-07). */
    @Bean
    LieuxDesUsagers lieuxDesUsagersInterventions(SejoursEnCours sejours, ModulesInactifs modules,
                                                 UnitesAutorisees unitesAutoriseesInterventions) {
        return new LieuxDesUsagers(sejours, modules, unitesAutoriseesInterventions);
    }

    @Bean
    ListerInterventionsGestionnaire listerInterventionsGestionnaire(InterventionLecture lecture,
                                                                    UsagersDesUnites usagersDesUnitesInterventions, Habillage habillage,
                                                                    LieuxDesUsagers lieuxDesUsagersInterventions) {
        return new ListerInterventionsGestionnaire(lecture, usagersDesUnitesInterventions, habillage, lieuxDesUsagersInterventions);
    }

    @Bean
    LireOptionsFiltresInterventionsGestionnaire lireOptionsFiltresInterventionsGestionnaire(
            UnitesAutorisees unitesAutoriseesInterventions) {
        return new LireOptionsFiltresInterventionsGestionnaire(unitesAutoriseesInterventions);
    }

    @Bean
    LireInterventionGestionnaire lireInterventionGestionnaire(InterventionLecture lecture, Habillage habillage) {
        return new LireInterventionGestionnaire(lecture, habillage);
    }

    @Bean
    ListerCataloguesInterventionGestionnaire listerCataloguesInterventionGestionnaire(CataloguesIntervention catalogues) {
        return new ListerCataloguesInterventionGestionnaire(catalogues);
    }
}
