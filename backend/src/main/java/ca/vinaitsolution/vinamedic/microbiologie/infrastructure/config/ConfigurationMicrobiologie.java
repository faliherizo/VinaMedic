package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.HistoriqueResultats;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.gestionnaire.RecevoirAntibiogrammesGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.mappeur.LibellesAntibiogrammeMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.application.mappeur.TraductionAntibiogrammeMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeLecture;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.ListerAntibiogrammesGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationMicrobiologie {

    @Bean
    TraductionAntibiogrammeMappeur traductionAntibiogrammeMappeur(DesignationsCatalogues designations,
                                                                            ValeursCatalogue catalogues,
                                                                            ReferentielAntimicrobiens antimicrobiens,
                                                                            CataloguesLaboratoire laboratoire) {
        return new TraductionAntibiogrammeMappeur(designations, catalogues, antimicrobiens, laboratoire);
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
                                                                          TraductionAntibiogrammeMappeur traduction,
                                                                          RecevoirAntibiogrammesGestionnaire.Laboratoire laboratoire,
                                                                          RecevoirAntibiogrammesGestionnaire.Services services) {
        return new RecevoirAntibiogrammesGestionnaire(antibiogrammes, traduction, laboratoire, services);
    }

    @Bean
    LibellesAntibiogrammeMappeur libellesAntibiogrammeMappeur(CataloguesLaboratoire laboratoire, ValeursCatalogue catalogues,
                                                              ReferentielAntimicrobiens antimicrobiens) {
        return new LibellesAntibiogrammeMappeur(laboratoire, catalogues, antimicrobiens);
    }

    @Bean
    ListerAntibiogrammesGestionnaire listerAntibiogrammesGestionnaire(AntibiogrammeLecture lecture, RepertoirePatients patients,
                                                                      LibellesAntibiogrammeMappeur libelles) {
        return new ListerAntibiogrammesGestionnaire(lecture, patients, libelles);
    }
}
