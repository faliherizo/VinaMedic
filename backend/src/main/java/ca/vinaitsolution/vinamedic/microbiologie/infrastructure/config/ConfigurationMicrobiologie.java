package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.HistoriqueResultats;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.gestionnaire.RecevoirAntibiogrammesGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.LibellesAntibiogrammeGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.gestionnaire.TraductionAntibiogrammeGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeLecture;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.ListerAntibiogrammesGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.gestionnaire.DefinirParametresCumulGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeCumuleLecture;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ExportAntibiogrammeCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.CalculerAntibiogrammeCumuleGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.ExporterAntibiogrammeCumuleGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.LireOptionsCumulGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.LireParametresCumulGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.ParametresCumulRepository;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ConfigurationMicrobiologie {

    @Bean
    TraductionAntibiogrammeGestionnaire traductionAntibiogrammeGestionnaire(DesignationsCatalogues designations,
                                                                            ValeursCatalogue catalogues,
                                                                            ReferentielAntimicrobiens antimicrobiens,
                                                                            CataloguesLaboratoire laboratoire) {
        return new TraductionAntibiogrammeGestionnaire(designations, catalogues, antimicrobiens, laboratoire);
    }

    @Bean
    RecevoirAntibiogrammesGestionnaire.Laboratoire laboratoireReceptionAntibiogrammes(CataloguesLaboratoire catalogues,
                                                                                      HistoriqueResultats resultats) {
        return new RecevoirAntibiogrammesGestionnaire.Laboratoire(catalogues, resultats);
    }

    @Bean
    RecevoirAntibiogrammesGestionnaire.Services servicesReceptionAntibiogrammes(GenerateurIdentifiant generateur, Horloge horloge,
                                                                                PublicateurEvenements publicateur,
                                                                                ModulesInactifs modules) {
        return new RecevoirAntibiogrammesGestionnaire.Services(generateur, horloge, publicateur, modules);
    }

    @Bean
    RecevoirAntibiogrammesGestionnaire recevoirAntibiogrammesGestionnaire(AntibiogrammeRepository antibiogrammes,
                                                                          TraductionAntibiogrammeGestionnaire traduction,
                                                                          RecevoirAntibiogrammesGestionnaire.Laboratoire laboratoire,
                                                                          RecevoirAntibiogrammesGestionnaire.Services services) {
        return new RecevoirAntibiogrammesGestionnaire(antibiogrammes, traduction, laboratoire, services);
    }

    @Bean
    LibellesAntibiogrammeGestionnaire libellesAntibiogrammeGestionnaire(CataloguesLaboratoire laboratoire, ValeursCatalogue catalogues,
                                                              ReferentielAntimicrobiens antimicrobiens) {
        return new LibellesAntibiogrammeGestionnaire(laboratoire, catalogues, antimicrobiens);
    }

    @Bean
    CalculerAntibiogrammeCumuleGestionnaire calculerAntibiogrammeCumuleGestionnaire(ParametresCumulRepository parametres,
                                                                                    PresencesUnites presences,
                                                                                    AntibiogrammeCumuleLecture lecture,
                                                                                    LibellesAntibiogrammeGestionnaire libelles) {
        return new CalculerAntibiogrammeCumuleGestionnaire(parametres, presences, lecture, libelles);
    }

    @Bean
    ExporterAntibiogrammeCumuleGestionnaire exporterAntibiogrammeCumuleGestionnaire(CalculerAntibiogrammeCumuleGestionnaire calcul,
                                                                                    List<ExportAntibiogrammeCumule> formats) {
        return new ExporterAntibiogrammeCumuleGestionnaire(calcul, formats);
    }

    @Bean
    LireParametresCumulGestionnaire lireParametresCumulGestionnaire(ParametresCumulRepository parametres,
                                                                    CataloguesLaboratoire laboratoire, ValeursCatalogue catalogues) {
        return new LireParametresCumulGestionnaire(parametres, laboratoire, catalogues);
    }

    @Bean
    DefinirParametresCumulGestionnaire definirParametresCumulGestionnaire(ParametresCumulRepository parametres,
                                                                          CataloguesLaboratoire laboratoire,
                                                                          ValeursCatalogue catalogues, Horloge horloge) {
        return new DefinirParametresCumulGestionnaire(parametres, laboratoire, catalogues, horloge);
    }

    @Bean
    LireOptionsCumulGestionnaire.Catalogues cataloguesOptionsCumul(ValeursCatalogue valeurs, DesignationsCatalogues designations) {
        return new LireOptionsCumulGestionnaire.Catalogues(valeurs, designations);
    }

    @Bean
    LireOptionsCumulGestionnaire lireOptionsCumulGestionnaire(RepertoireInstallations structure, CataloguesLaboratoire laboratoire,
                                                              LireOptionsCumulGestionnaire.Catalogues catalogues,
                                                              LibellesAntibiogrammeGestionnaire libelles) {
        return new LireOptionsCumulGestionnaire(structure, laboratoire, catalogues, libelles);
    }

    @Bean
    ListerAntibiogrammesGestionnaire listerAntibiogrammesGestionnaire(AntibiogrammeLecture lecture, RepertoirePatients patients,
                                                                      LibellesAntibiogrammeGestionnaire libelles) {
        return new ListerAntibiogrammesGestionnaire(lecture, patients, libelles);
    }
}
