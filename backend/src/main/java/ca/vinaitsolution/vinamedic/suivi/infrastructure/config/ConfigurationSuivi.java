package ca.vinaitsolution.vinamedic.suivi.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.HistoriqueAntibiogrammes;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursPatient;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsPatient;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ConsulterLigneTempsGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.service.CompositionAntibiotiques;
import ca.vinaitsolution.vinamedic.suivi.application.service.CompositionResultats;
import ca.vinaitsolution.vinamedic.suivi.application.service.LibellesLigneTemps;
import ca.vinaitsolution.vinamedic.suivi.application.service.SourcesLigneTemps;
import ca.vinaitsolution.vinamedic.suivi.domaine.service.ContinuiteAdministrations;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.EcartTolere;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FuseauPlateforme;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.proprietes.ProprietesSuivi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Composition du module suivi (VM-08) : la ligne du temps lit les ports publiés des modules propriétaires (ADR 0049). */
@Configuration
public class ConfigurationSuivi {

    @Bean
    LibellesLigneTemps libellesLigneTemps(CataloguesLaboratoire laboratoire, DesignationsCatalogues designations,
                                          ValeursCatalogue catalogues, ReferentielAntimicrobiens antimicrobiens) {
        return new LibellesLigneTemps(laboratoire, designations, catalogues, antimicrobiens);
    }

    @Bean
    CompositionAntibiotiques compositionAntibiotiques(AdministrationsPatient administrations, ProprietesSuivi proprietes,
                                                      LibellesLigneTemps libelles) {
        return new CompositionAntibiotiques(administrations,
                new ContinuiteAdministrations(new EcartTolere(proprietes.joursSansAdministrationToleres())), libelles);
    }

    @Bean
    CompositionResultats compositionResultats(ResultatsPatient resultats, HistoriqueAntibiogrammes antibiogrammes,
                                              LibellesLigneTemps libelles, Clock horloge) {
        return new CompositionResultats(resultats, antibiogrammes, libelles, new FuseauPlateforme(horloge.getZone()));
    }

    @Bean
    SourcesLigneTemps sourcesLigneTemps(SejoursPatient sejours, CompositionAntibiotiques antibiotiques,
                                        CompositionResultats resultats, ModulesInactifs modules) {
        return new SourcesLigneTemps(sejours, antibiotiques, resultats, modules);
    }

    @Bean
    ConsulterLigneTempsGestionnaire consulterLigneTempsGestionnaire(RepertoirePatients patients, SourcesLigneTemps sources,
                                                                    Horloge horloge, PublicateurEvenements publicateur) {
        return new ConsulterLigneTempsGestionnaire(patients, sources, horloge, publicateur);
    }
}
