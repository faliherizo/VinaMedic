package ca.vinaitsolution.vinamedic.suivi.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.application.port.ResolutionPermissions;
import ca.vinaitsolution.vinamedic.decision.application.port.ResumesAlertes;
import ca.vinaitsolution.vinamedic.commun.application.port.PersonnesHabilitees;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.CreerListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.InscrireUsagerListeGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.ModifierUsagerListeGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.PrendreEnChargeSuiviGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.RenommerListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.TransfererSuiviGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.port.ExportListeTravail;
import ca.vinaitsolution.vinamedic.suivi.application.port.ListeTravailLecture;
import ca.vinaitsolution.vinamedic.suivi.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ConsulterListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ExporterListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.LireListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.LireOptionsListesGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.LireValeursFiltresListeGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.LireSuiviUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ListerDestinatairesGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ListerListesTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.service.CompositionUsagersListe;
import ca.vinaitsolution.vinamedic.suivi.application.service.EcritureSuivi;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeUsagers;
import ca.vinaitsolution.vinamedic.suivi.application.service.ResponsablesSuivi;
import ca.vinaitsolution.vinamedic.suivi.application.service.SourcesListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.EntreeListeRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.ListeTravailRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.SuiviUsagerRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FuseauPlateforme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;

/**
 * Composition des listes de travail et du suivi (VM-09) : composition à la lecture des ports publiés de parcours, decision,
 * organisation et identite (ADR 0053) ; écriture du suivi et journal dans une unité de travail.
 */
@Configuration
public class ConfigurationListesTravail {

    @Bean
    PorteeListes porteeListes(ListeTravailRepository listes, RepertoireInstallations structure, PorteeUtilisateur utilisateur) {
        return new PorteeListes(listes, structure, utilisateur);
    }

    @Bean
    PorteeUsagers porteeUsagers(RepertoirePatients patients, PorteeUtilisateur utilisateur, SejoursEnCours sejours,
                                ResolutionPermissions resolution) {
        return new PorteeUsagers(patients, utilisateur, sejours, resolution);
    }

    @Bean
    SourcesListe sourcesListe(SejoursEnCours sejours, EntreeListeRepository entrees, ResumesAlertes alertes, ModulesInactifs modules) {
        return new SourcesListe(sejours, entrees, alertes, modules);
    }

    @Bean
    CompositionUsagersListe compositionUsagersListe(SourcesListe sources, PorteeListes portee, Horloge horloge, Clock horlogeSysteme) {
        return new CompositionUsagersListe(sources, portee, horloge, new FuseauPlateforme(horlogeSysteme.getZone()));
    }

    @Bean
    ResponsablesSuivi responsablesSuivi(SuiviUsagerRepository suivis, AnnuaireAuteurs annuaire) {
        return new ResponsablesSuivi(suivis, annuaire);
    }

    @Bean
    EcritureSuivi ecritureSuivi(SuiviUsagerRepository suivis, UniteDeTravail unite, PublicateurEvenements publicateur) {
        return new EcritureSuivi(suivis, unite, publicateur);
    }

    @Bean
    CreerListeTravailGestionnaire creerListeTravailGestionnaire(PorteeListes portee, Horloge horloge, GenerateurIdentifiant identifiants) {
        return new CreerListeTravailGestionnaire(portee, horloge, identifiants);
    }

    @Bean
    RenommerListeTravailGestionnaire renommerListeTravailGestionnaire(PorteeListes portee, Horloge horloge) {
        return new RenommerListeTravailGestionnaire(portee, horloge);
    }

    @Bean
    InscrireUsagerListeGestionnaire inscrireUsagerListeGestionnaire(PorteeListes portee, EntreeListeRepository entrees,
                                                                    PorteeUsagers usagers, Horloge horloge) {
        return new InscrireUsagerListeGestionnaire(portee, entrees, usagers, horloge);
    }

    @Bean
    ModifierUsagerListeGestionnaire modifierUsagerListeGestionnaire(PorteeListes portee, EntreeListeRepository entrees, Horloge horloge,
                                                                    PorteeUsagers usagers) {
        return new ModifierUsagerListeGestionnaire(portee, entrees, horloge, usagers);
    }

    @Bean
    PrendreEnChargeSuiviGestionnaire prendreEnChargeSuiviGestionnaire(PorteeUsagers usagers, PersonnesHabilitees personnes,
                                                                      EcritureSuivi ecriture, Horloge horloge) {
        return new PrendreEnChargeSuiviGestionnaire(usagers, personnes, ecriture, horloge);
    }

    @Bean
    TransfererSuiviGestionnaire transfererSuiviGestionnaire(PersonnesHabilitees personnes, EcritureSuivi ecriture, Horloge horloge,
                                                            PorteeUsagers usagers) {
        return new TransfererSuiviGestionnaire(personnes, ecriture, horloge, usagers);
    }

    @Bean
    ListerListesTravailGestionnaire listerListesTravailGestionnaire(ListeTravailLecture lecture, PorteeListes portee) {
        return new ListerListesTravailGestionnaire(lecture, portee);
    }

    @Bean
    LireListeTravailGestionnaire lireListeTravailGestionnaire(PorteeListes portee) {
        return new LireListeTravailGestionnaire(portee);
    }

    @Bean
    LireOptionsListesGestionnaire lireOptionsListesGestionnaire(PorteeListes portee, SejoursEnCours sejours, ModulesInactifs modules) {
        return new LireOptionsListesGestionnaire(portee, sejours, modules);
    }

    @Bean
    LireValeursFiltresListeGestionnaire lireValeursFiltresListeGestionnaire(PorteeListes portee, CompositionUsagersListe composition) {
        return new LireValeursFiltresListeGestionnaire(portee, composition);
    }

    @Bean
    ConsulterListeTravailGestionnaire consulterListeTravailGestionnaire(PorteeListes portee, CompositionUsagersListe composition,
                                                                        ResponsablesSuivi responsables) {
        return new ConsulterListeTravailGestionnaire(portee, composition, responsables);
    }

    @Bean
    ExporterListeTravailGestionnaire exporterListeTravailGestionnaire(PorteeListes portee, CompositionUsagersListe composition,
                                                                      ResponsablesSuivi responsables, List<ExportListeTravail> formats) {
        return new ExporterListeTravailGestionnaire(portee, composition, responsables, formats);
    }

    @Bean
    LireSuiviUsagerGestionnaire lireSuiviUsagerGestionnaire(PorteeUsagers usagers, SuiviUsagerRepository suivis,
                                                            AnnuaireAuteurs annuaire) {
        return new LireSuiviUsagerGestionnaire(usagers, suivis, annuaire);
    }

    @Bean
    ListerDestinatairesGestionnaire listerDestinatairesGestionnaire(PersonnesHabilitees personnes) {
        return new ListerDestinatairesGestionnaire(personnes);
    }
}
