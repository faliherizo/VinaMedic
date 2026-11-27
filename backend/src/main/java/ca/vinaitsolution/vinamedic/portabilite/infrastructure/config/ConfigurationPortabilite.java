package ca.vinaitsolution.vinamedic.portabilite.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.patient.application.port.IdentifiantsEnClair;
import ca.vinaitsolution.vinamedic.portabilite.application.commande.gestionnaire.ExporterTenantGestionnaire;
import ca.vinaitsolution.vinamedic.portabilite.application.commande.gestionnaire.ProduireArchiveGestionnaire;
import ca.vinaitsolution.vinamedic.portabilite.application.port.ArchiveTenant;
import ca.vinaitsolution.vinamedic.portabilite.application.port.ExportLecture;
import ca.vinaitsolution.vinamedic.portabilite.application.requete.gestionnaire.ListerExportsGestionnaire;
import ca.vinaitsolution.vinamedic.portabilite.domaine.port.RegistreExportsRepository;
import ca.vinaitsolution.vinamedic.portabilite.infrastructure.archive.adaptateur.ArchiveTenantZipAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class ConfigurationPortabilite {

    @Bean
    ArchiveTenantZipAdaptateur.Dependances dependancesArchive(PorteeLocataire portee, IdentifiantsEnClair identifiants, Horloge horloge,
                                                              JsonMapper json) {
        return new ArchiveTenantZipAdaptateur.Dependances(portee, identifiants, horloge, json);
    }

    @Bean
    ExporterTenantGestionnaire exporterTenantGestionnaire(RegistreExportsRepository registre, GenerateurIdentifiant generateur, Horloge horloge) {
        return new ExporterTenantGestionnaire(registre, generateur, horloge);
    }

    @Bean
    ProduireArchiveGestionnaire produireArchiveGestionnaire(ArchiveTenant archive) {
        return new ProduireArchiveGestionnaire(archive);
    }

    @Bean
    ListerExportsGestionnaire listerExportsGestionnaire(ExportLecture lecture) {
        return new ListerExportsGestionnaire(lecture);
    }
}
