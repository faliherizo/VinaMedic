package ca.vinaitsolution.vinamedic.rapport.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.rapport.application.commande.gestionnaire.CreerModeleRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.commande.gestionnaire.ModifierModeleRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.port.ExportRapport;
import ca.vinaitsolution.vinamedic.rapport.application.port.ModeleRapportLecture;
import ca.vinaitsolution.vinamedic.rapport.application.port.SourceRapport;
import ca.vinaitsolution.vinamedic.rapport.application.port.ValeursDimension;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ExecuterModeleRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ExecuterRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ExporterModeleRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ExporterRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ListerModelesRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ListerTypesRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ListerValeursFiltreGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.service.RegistreSources;
import ca.vinaitsolution.vinamedic.rapport.domaine.port.ModeleRapportRepository;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.export.adaptateur.ExportPdfAdaptateur;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.adaptateur.ModeleRapportRepositoryAdaptateur;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.util.List;

/** Rapports (VM-15) : registre des sources, formats d'export, gestionnaires. */
@Configuration
public class ConfigurationRapport {

    @Bean
    ModeleRapportRepositoryAdaptateur.Outils outilsModelesRapport(PorteeLocataire portee, JdbcClient jdbc) {
        return new ModeleRapportRepositoryAdaptateur.Outils(portee, jdbc);
    }

    @Bean
    RegistreSources registreSourcesRapport(List<SourceRapport> sources) {
        return new RegistreSources(sources);
    }

    @Bean
    ExportPdfAdaptateur exportPdfRapport(MessageSource messages, Clock horloge) throws IOException {
        return new ExportPdfAdaptateur(messages, new ExportPdfAdaptateur.Polices(police("NotoSans-Regular.ttf"), police("NotoSans-Bold.ttf")),
                horloge.getZone());
    }

    private static byte[] police(String fichier) throws IOException {
        try (InputStream flux = new ClassPathResource("polices/" + fichier).getInputStream()) {
            return flux.readAllBytes();
        }
    }

    @Bean
    ListerTypesRapportGestionnaire listerTypesRapportGestionnaire(RegistreSources sources) {
        return new ListerTypesRapportGestionnaire(sources);
    }

    @Bean
    ListerModelesRapportGestionnaire listerModelesRapportGestionnaire(ModeleRapportLecture lecture) {
        return new ListerModelesRapportGestionnaire(lecture);
    }

    @Bean
    CreerModeleRapportGestionnaire creerModeleRapportGestionnaire(ModeleRapportRepository modeles, RegistreSources sources,
                                                                  GenerateurIdentifiant identifiants, Horloge horloge) {
        return new CreerModeleRapportGestionnaire(modeles, new CreerModeleRapportGestionnaire.Services(sources, identifiants, horloge));
    }

    @Bean
    ModifierModeleRapportGestionnaire modifierModeleRapportGestionnaire(ModeleRapportRepository modeles, RegistreSources sources,
                                                                        Horloge horloge) {
        return new ModifierModeleRapportGestionnaire(modeles, sources, horloge);
    }

    @Bean
    ExecuterRapportGestionnaire executerRapportGestionnaire(RegistreSources sources, Horloge horloge) {
        return new ExecuterRapportGestionnaire(sources, horloge);
    }

    @Bean
    ExecuterModeleRapportGestionnaire executerModeleRapportGestionnaire(ModeleRapportRepository modeles, ExecuterRapportGestionnaire execution) {
        return new ExecuterModeleRapportGestionnaire(modeles, execution);
    }

    @Bean
    ExporterRapportGestionnaire exporterRapportGestionnaire(ExecuterRapportGestionnaire execution, List<ExportRapport> formats,
                                                            Horloge horloge) {
        return new ExporterRapportGestionnaire(execution, formats, horloge);
    }

    @Bean
    ExporterModeleRapportGestionnaire exporterModeleRapportGestionnaire(ModeleRapportRepository modeles,
                                                                        ExporterRapportGestionnaire exportation) {
        return new ExporterModeleRapportGestionnaire(modeles, exportation);
    }

    @Bean
    ListerValeursFiltreGestionnaire listerValeursFiltreGestionnaire(List<ValeursDimension> dimensions) {
        return new ListerValeursFiltreGestionnaire(dimensions);
    }
}
