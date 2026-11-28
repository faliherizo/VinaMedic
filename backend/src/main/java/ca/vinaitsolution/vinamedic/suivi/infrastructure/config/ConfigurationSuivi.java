package ca.vinaitsolution.vinamedic.suivi.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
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
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.AntibiotiquesLigneTempsGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ConsulterLigneTempsGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.LibellesLigneTempsGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ResultatsLigneTempsGestionnaire;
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
    LibellesLigneTempsGestionnaire libellesLigneTempsGestionnaire(CataloguesLaboratoire laboratoire,
                                                                  DesignationsCatalogues designations,
                                                                  ValeursCatalogue catalogues,
                                                                  ReferentielAntimicrobiens antimicrobiens) {
        return new LibellesLigneTempsGestionnaire(laboratoire, designations, catalogues, antimicrobiens);
    }

    @Bean
    AntibiotiquesLigneTempsGestionnaire antibiotiquesLigneTempsGestionnaire(AdministrationsPatient administrations,
                                                                            ProprietesSuivi proprietes,
                                                                            LibellesLigneTempsGestionnaire libelles) {
        return new AntibiotiquesLigneTempsGestionnaire(administrations,
                new ContinuiteAdministrations(new EcartTolere(proprietes.joursSansAdministrationToleres())), libelles);
    }

    @Bean
    ResultatsLigneTempsGestionnaire resultatsLigneTempsGestionnaire(ResultatsPatient resultats,
                                                                    HistoriqueAntibiogrammes antibiogrammes,
                                                                    LibellesLigneTempsGestionnaire libelles, Clock horloge) {
        return new ResultatsLigneTempsGestionnaire(resultats, antibiogrammes, libelles, new FuseauPlateforme(horloge.getZone()));
    }

    @Bean
    ConsulterLigneTempsGestionnaire.Sources sourcesLigneTemps(AntibiotiquesLigneTempsGestionnaire antibiotiques,
                                                              ResultatsLigneTempsGestionnaire resultats) {
        return new ConsulterLigneTempsGestionnaire.Sources(antibiotiques, resultats);
    }

    @Bean
    ConsulterLigneTempsGestionnaire.Services servicesLigneTemps(Horloge horloge, PublicateurEvenements publicateur) {
        return new ConsulterLigneTempsGestionnaire.Services(horloge, publicateur);
    }

    @Bean
    ConsulterLigneTempsGestionnaire consulterLigneTempsGestionnaire(RepertoirePatients patients, SejoursPatient sejours,
                                                                    ConsulterLigneTempsGestionnaire.Sources sources,
                                                                    ConsulterLigneTempsGestionnaire.Services services) {
        return new ConsulterLigneTempsGestionnaire(patients, sejours, sources, services);
    }
}
