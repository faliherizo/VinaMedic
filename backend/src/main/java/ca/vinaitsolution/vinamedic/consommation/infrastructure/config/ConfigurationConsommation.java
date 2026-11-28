package ca.vinaitsolution.vinamedic.consommation.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.consommation.application.commande.gestionnaire.DefinirConversionUniteGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.port.ConversionUniteLecture;
import ca.vinaitsolution.vinamedic.consommation.application.port.SourcesConsommation;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.CalculerConsommationGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.LireAntibiotiquesInfectionGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.LireDimensionsConsommationGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.ListerConversionsUnitesGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.domaine.port.ConversionUniteRepository;
import ca.vinaitsolution.vinamedic.consommation.infrastructure.sources.adaptateur.SourcesConsommationAdaptateur;
import ca.vinaitsolution.vinamedic.organisation.application.port.StructureInstallations;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Câblage du module consommation (VM-07) : calcul, fenêtres d'un usager, dimensions, conversions d'unités. */
@Configuration
public class ConfigurationConsommation {

    @Bean
    SourcesConsommation sourcesConsommation(CatalogueDdd catalogue,
                                                                 AdministrationsAntimicrobiens administrations,
                                                                 PresencesUnites presences,
                                                                 ConversionUniteRepository conversions) {
        return new SourcesConsommationAdaptateur(catalogue, administrations, presences, conversions);
    }

    @Bean
    CalculerConsommationGestionnaire calculerConsommationGestionnaire(SourcesConsommation sources,
                                                                      StructureInstallations structure) {
        return new CalculerConsommationGestionnaire(sources, structure);
    }

    @Bean
    LireAntibiotiquesInfectionGestionnaire lireAntibiotiquesInfectionGestionnaire(RepertoirePatients patients,
            CatalogueDdd catalogue, AdministrationsAntimicrobiens administrations, ConversionUniteRepository conversions) {
        return new LireAntibiotiquesInfectionGestionnaire(patients, catalogue, administrations, conversions);
    }

    @Bean
    LireDimensionsConsommationGestionnaire lireDimensionsConsommationGestionnaire(CatalogueDdd catalogue,
                                                                                  StructureInstallations structure) {
        return new LireDimensionsConsommationGestionnaire(catalogue, structure);
    }

    @Bean
    ListerConversionsUnitesGestionnaire listerConversionsUnitesGestionnaire(ConversionUniteLecture lecture) {
        return new ListerConversionsUnitesGestionnaire(lecture);
    }

    @Bean
    DefinirConversionUniteGestionnaire definirConversionUniteGestionnaire(ConversionUniteRepository conversions,
                                                                          GenerateurIdentifiant generateur, Horloge horloge) {
        return new DefinirConversionUniteGestionnaire(conversions, generateur, horloge);
    }
}
