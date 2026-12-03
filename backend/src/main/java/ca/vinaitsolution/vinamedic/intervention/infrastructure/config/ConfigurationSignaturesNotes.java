package ca.vinaitsolution.vinamedic.intervention.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DefinirSignatureNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.port.CachetPdf;
import ca.vinaitsolution.vinamedic.intervention.application.port.ScellementNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.adaptateur.CachetPdfAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesCertificatsNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesSignatureNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.MagasinCertificats;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementCertificatAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementEd25519Adaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementParStrategieAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/** Signature des notes (ADR 0054, ADR 0061) : sceau de la plateforme, cachet de l'établissement, aiguillage par tenant. */
@Configuration
public class ConfigurationSignaturesNotes {

    /** Clé du coffre exigée hors développement local et essais (ADR 0054). */
    @Bean
    ScellementEd25519Adaptateur scellementPlateforme(ProprietesSignatureNotes proprietes, Environment environnement) {
        return environnement.matchesProfiles("local", "test") ? ScellementEd25519Adaptateur.depuis(proprietes)
                : ScellementEd25519Adaptateur.exige(proprietes);
    }

    /** Certificats des établissements lus du coffre au démarrage ; un magasin illisible arrête le démarrage. */
    @Bean
    MagasinCertificats magasinCertificats(ProprietesCertificatsNotes proprietes) {
        return MagasinCertificats.lire(proprietes.certificats());
    }

    @Bean
    ScellementCertificatAdaptateur scellementEtablissement(MagasinCertificats magasin, Horloge horloge) {
        return new ScellementCertificatAdaptateur(magasin, horloge);
    }

    @Bean
    ScellementNotes scellementNotes(ScellementEd25519Adaptateur plateforme, ScellementCertificatAdaptateur etablissement,
                                    ParametresNotesRepository parametres) {
        return new ScellementParStrategieAdaptateur(plateforme, etablissement, parametres);
    }

    @Bean
    CachetPdf cachetPdf(ScellementCertificatAdaptateur etablissement, ParametresNotesRepository parametres, Horloge horloge) {
        return new CachetPdfAdaptateur(etablissement, parametres, horloge);
    }

    @Bean
    DefinirSignatureNotesGestionnaire definirSignatureNotesGestionnaire(ParametresNotesRepository parametres,
                                                                        ScellementCertificatAdaptateur certificats) {
        return new DefinirSignatureNotesGestionnaire(parametres, certificats);
    }
}
