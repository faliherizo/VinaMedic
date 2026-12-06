package ca.vinaitsolution.vinamedic.decision.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.ApprouverVersionGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.CreerRegleGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.DeclarerAlerteImpertinenteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.EvaluerUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.InscrireUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.MarquerAlerteVueGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.RedigerVersionGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.ReevaluerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.RefuserVersionGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.ReporterAlerteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.AlerteLecture;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.application.port.ContexteClinique;
import ca.vinaitsolution.vinamedic.decision.application.port.EchellePriorites;
import ca.vinaitsolution.vinamedic.decision.application.port.RegleLecture;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireAlerteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireOptionsFiltresAlertesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireRegleGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerAlertesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerPrioritesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerReglesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerStrategiesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.service.LieuxDesUsagers;
import ca.vinaitsolution.vinamedic.decision.application.service.UnitesAutorisees;
import ca.vinaitsolution.vinamedic.decision.application.service.UsagersDesUnites;
import ca.vinaitsolution.vinamedic.decision.application.validator.ContenuRegleValidator;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.infrastructure.clinique.adaptateur.ContexteCliniqueAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.evenement.DepistageEcouteur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.ConsommationBoiteAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.PassageQuotidienAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.proprietes.ProprietesDecision;
import ca.vinaitsolution.vinamedic.decision.infrastructure.securite.ReglesAccesDecision;
import ca.vinaitsolution.vinamedic.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsPatient;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Câblage du module decision : seule cette classe choisit les implémentations (inversion des dépendances). */
@Configuration
public class ConfigurationDecision {

    @Bean
    PolitiquesDepistage politiquesDepistage() {
        return PolitiquesDepistage.livrees();
    }

    @Bean
    ContenuRegleValidator contenuRegleValidator(PolitiquesDepistage politiques, ReferentielAntimicrobiens referentiel,
                                                EchellePriorites echelle) {
        return new ContenuRegleValidator(politiques, referentiel, echelle);
    }

    @Bean
    CreerRegleGestionnaire creerRegleGestionnaire(RegleRepository regles, ContenuRegleValidator validateur,
                                                  GenerateurIdentifiant generateur, Horloge horloge) {
        return new CreerRegleGestionnaire(regles, validateur, generateur, horloge);
    }

    @Bean
    RedigerVersionGestionnaire redigerVersionGestionnaire(RegleRepository regles, ContenuRegleValidator validateur, Horloge horloge) {
        return new RedigerVersionGestionnaire(regles, validateur, horloge);
    }

    @Bean
    ApprouverVersionGestionnaire approuverVersionGestionnaire(RegleRepository regles, Horloge horloge) {
        return new ApprouverVersionGestionnaire(regles, horloge);
    }

    @Bean
    RefuserVersionGestionnaire refuserVersionGestionnaire(RegleRepository regles, Horloge horloge) {
        return new RefuserVersionGestionnaire(regles, horloge);
    }

    @Bean
    MarquerAlerteVueGestionnaire marquerAlerteVueGestionnaire(AlerteRepository alertes, Horloge horloge) {
        return new MarquerAlerteVueGestionnaire(alertes, horloge);
    }

    @Bean
    ReporterAlerteGestionnaire reporterAlerteGestionnaire(AlerteRepository alertes, Horloge horloge) {
        return new ReporterAlerteGestionnaire(alertes, horloge);
    }

    @Bean
    DeclarerAlerteImpertinenteGestionnaire declarerAlerteImpertinenteGestionnaire(AlerteRepository alertes, Horloge horloge) {
        return new DeclarerAlerteImpertinenteGestionnaire(alertes, horloge);
    }

    @Bean
    EvaluerUsagerGestionnaire.Depistage lecturesDepistage(ContexteClinique contexte, EchellePriorites echelle,
                                                          PolitiquesDepistage politiques) {
        return new EvaluerUsagerGestionnaire.Depistage(contexte, echelle, politiques);
    }

    @Bean
    EvaluerUsagerGestionnaire.Services servicesDepistage(ModulesInactifs modules, PublicateurEvenements publicateur,
                                                         GenerateurIdentifiant generateur, Horloge horloge) {
        return new EvaluerUsagerGestionnaire.Services(modules, publicateur, generateur, horloge);
    }

    @Bean
    EvaluerUsagerGestionnaire evaluerUsagerGestionnaire(RegleRepository regles, AlerteRepository alertes,
                                                        EvaluerUsagerGestionnaire.Depistage depistage,
                                                        EvaluerUsagerGestionnaire.Services services) {
        return new EvaluerUsagerGestionnaire(regles, alertes, depistage, services);
    }

    @Bean
    ReevaluerGestionnaire reevaluerGestionnaire(BoiteDepistage boite, ModulesInactifs modules, Horloge horloge) {
        return new ReevaluerGestionnaire(boite, modules, horloge);
    }

    @Bean
    InscrireUsagerGestionnaire inscrireUsagerGestionnaire(BoiteDepistage boite, ModulesInactifs modules, Horloge horloge) {
        return new InscrireUsagerGestionnaire(boite, modules, horloge);
    }

    /** Unités proposées et acceptées en filtre : celles des installations où la lecture des alertes vaut (MT-07). */
    @Bean
    UnitesAutorisees unitesAutoriseesAlertes(RepertoireInstallations structure, PorteeUtilisateur portee) {
        return new UnitesAutorisees(structure, portee, ReglesAccesDecision.LIRE_ALERTES);
    }

    @Bean
    UsagersDesUnites usagersDesUnitesAlertes(SejoursEnCours sejours, ModulesInactifs modules, UnitesAutorisees unitesAutoriseesAlertes) {
        return new UsagersDesUnites(sejours, modules, unitesAutoriseesAlertes);
    }

    /** Lieu des usagers d'une page d'alertes : séjours des installations où la lecture des alertes vaut (VM-27, MT-07). */
    @Bean
    LieuxDesUsagers lieuxDesUsagersAlertes(SejoursEnCours sejours, ModulesInactifs modules, UnitesAutorisees unitesAutoriseesAlertes) {
        return new LieuxDesUsagers(sejours, modules, unitesAutoriseesAlertes);
    }

    @Bean
    ListerAlertesGestionnaire listerAlertesGestionnaire(AlerteLecture lecture, UsagersDesUnites usagersDesUnitesAlertes,
                                                        LieuxDesUsagers lieuxDesUsagersAlertes, Horloge horloge) {
        return new ListerAlertesGestionnaire(lecture, usagersDesUnitesAlertes, lieuxDesUsagersAlertes, horloge);
    }

    @Bean
    LireOptionsFiltresAlertesGestionnaire lireOptionsFiltresAlertesGestionnaire(UnitesAutorisees unitesAutoriseesAlertes,
                                                                                RegleLecture regles) {
        return new LireOptionsFiltresAlertesGestionnaire(unitesAutoriseesAlertes, regles);
    }

    @Bean
    LireAlerteGestionnaire lireAlerteGestionnaire(AlerteLecture lecture, LieuxDesUsagers lieuxDesUsagersAlertes, Horloge horloge) {
        return new LireAlerteGestionnaire(lecture, lieuxDesUsagersAlertes, horloge);
    }

    @Bean
    ListerReglesGestionnaire listerReglesGestionnaire(RegleLecture lecture, AnnuaireAuteurs annuaire, Horloge horloge) {
        return new ListerReglesGestionnaire(lecture, annuaire, horloge);
    }

    @Bean
    LireRegleGestionnaire lireRegleGestionnaire(RegleLecture lecture, AnnuaireAuteurs annuaire, Horloge horloge) {
        return new LireRegleGestionnaire(lecture, annuaire, horloge);
    }

    @Bean
    ListerPrioritesGestionnaire listerPrioritesGestionnaire(EchellePriorites echelle) {
        return new ListerPrioritesGestionnaire(echelle);
    }

    @Bean
    ListerStrategiesGestionnaire listerStrategiesGestionnaire(PolitiquesDepistage politiques) {
        return new ListerStrategiesGestionnaire(politiques);
    }

    /** Inscription à la boîte du dépistage dans la transaction de la réception (ADR 0048). */
    @Bean
    DepistageEcouteur depistageEcouteur(InscrireUsagerGestionnaire inscription) {
        return new DepistageEcouteur(inscription);
    }

    /** Consommation de la boîte : chaque usager dans sa transaction (ADR 0048). */
    @Bean
    ConsommationBoiteAdaptateur consommationBoiteAdaptateur(RepertoireLocatairesActifs locataires, EvaluerUsagerGestionnaire evaluation,
                                                            BoiteDepistage boite, ConsommationBoiteAdaptateur.Moyens moyens) {
        return new ConsommationBoiteAdaptateur(locataires, evaluation, boite, moyens);
    }

    @Bean
    ConsommationBoiteAdaptateur.Moyens moyensConsommationBoite(PlatformTransactionManager transactions, Horloge horloge,
                                                               MeterRegistry mesures, ProprietesDecision proprietes) {
        return new ConsommationBoiteAdaptateur.Moyens(new TransactionTemplate(transactions), horloge, mesures, proprietes.boite());
    }

    @Bean
    PassageQuotidienAdaptateur passageQuotidienAdaptateur(RepertoireLocatairesActifs locataires, ReevaluerGestionnaire reevaluation,
                                                          PlatformTransactionManager transactions) {
        return new PassageQuotidienAdaptateur(locataires, reevaluation, new TransactionTemplate(transactions));
    }

    /** Ports publiés de la pharmacie lus par le contexte clinique du dépistage. */
    @Bean
    ContexteCliniqueAdaptateur.Pharmacie pharmacieDepistage(AdministrationsPatient administrations, ReferentielAntimicrobiens referentiel) {
        return new ContexteCliniqueAdaptateur.Pharmacie(administrations, referentiel);
    }
}
