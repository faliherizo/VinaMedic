package ca.vinaitsolution.vinamedic.audit.infrastructure.config;

import ca.vinaitsolution.vinamedic.audit.application.requete.gestionnaire.ListerConsultationsGestionnaire;
import ca.vinaitsolution.vinamedic.audit.application.requete.gestionnaire.AttesterIsolementGestionnaire;
import ca.vinaitsolution.vinamedic.audit.application.port.InspectionIsolement;
import ca.vinaitsolution.vinamedic.audit.application.port.ConsultationLecture;
import ca.vinaitsolution.vinamedic.audit.application.port.ArchivePreuves;
import ca.vinaitsolution.vinamedic.audit.application.commande.gestionnaire.ProduireDossierPreuvesGestionnaire;
import ca.vinaitsolution.vinamedic.audit.application.commande.gestionnaire.ConsignerConsultationGestionnaire;
import ca.vinaitsolution.vinamedic.audit.application.commande.gestionnaire.ExporterJournalGestionnaire;
import ca.vinaitsolution.vinamedic.audit.application.commande.gestionnaire.JournaliserModificationGestionnaire;
import ca.vinaitsolution.vinamedic.audit.application.port.CalculEmpreinte;
import ca.vinaitsolution.vinamedic.audit.application.port.FormatJournal;
import ca.vinaitsolution.vinamedic.audit.application.port.JournalConfigurationLecture;
import ca.vinaitsolution.vinamedic.audit.application.requete.gestionnaire.LireVersionsGestionnaire;
import ca.vinaitsolution.vinamedic.audit.application.requete.gestionnaire.ListerJournalGestionnaire;
import ca.vinaitsolution.vinamedic.audit.application.requete.gestionnaire.VerifierChaineGestionnaire;
import ca.vinaitsolution.vinamedic.audit.domaine.port.ConsultationSensibleRepository;
import ca.vinaitsolution.vinamedic.audit.domaine.port.JournalConfigurationRepository;
import ca.vinaitsolution.vinamedic.audit.infrastructure.empreinte.adaptateur.EmpreinteSha256Adaptateur;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ConfigurationAudit {

    @Bean
    ConsignerConsultationGestionnaire consignerConsultationGestionnaire(ConsultationSensibleRepository journal,
                                                                        GenerateurIdentifiant generateur,
                                                                        Horloge horloge, PublicateurEvenements publicateur) {
        return new ConsignerConsultationGestionnaire(journal, generateur, horloge, publicateur);
    }

    @Bean
    CalculEmpreinte calculEmpreinte() {
        return new EmpreinteSha256Adaptateur(EmpreinteSha256Adaptateur.SHA_256);
    }

    @Bean
    JournaliserModificationGestionnaire journaliserModificationGestionnaire(JournalConfigurationRepository journal, Horloge horloge,
                                                                            CalculEmpreinte calcul) {
        return new JournaliserModificationGestionnaire(journal, horloge, calcul);
    }

    @Bean
    ListerJournalGestionnaire listerJournalGestionnaire(JournalConfigurationLecture lecture) {
        return new ListerJournalGestionnaire(lecture);
    }

    @Bean
    LireVersionsGestionnaire lireVersionsGestionnaire(JournalConfigurationLecture lecture) {
        return new LireVersionsGestionnaire(lecture);
    }

    @Bean
    VerifierChaineGestionnaire verifierChaineGestionnaire(JournalConfigurationLecture lecture, CalculEmpreinte calcul) {
        return new VerifierChaineGestionnaire(lecture, calcul);
    }

    @Bean
    ExporterJournalGestionnaire exporterJournalGestionnaire(JournalConfigurationLecture lecture, VerifierChaineGestionnaire verification,
                                                            List<FormatJournal> formats) {
        return new ExporterJournalGestionnaire(lecture, verification, formats);
    }

    @Bean
    ListerConsultationsGestionnaire listerConsultationsGestionnaire(ConsultationLecture lecture) {
        return new ListerConsultationsGestionnaire(lecture);
    }

    @Bean
    AttesterIsolementGestionnaire attesterIsolementGestionnaire(InspectionIsolement inspection, Horloge horloge) {
        return new AttesterIsolementGestionnaire(inspection, horloge);
    }

    @Bean
    ProduireDossierPreuvesGestionnaire produireDossierPreuvesGestionnaire(ExporterJournalGestionnaire journal, ConsultationLecture consultations,
                                                                          AttesterIsolementGestionnaire isolement, ArchivePreuves archive) {
        return new ProduireDossierPreuvesGestionnaire(journal, consultations, isolement, archive);
    }
}
