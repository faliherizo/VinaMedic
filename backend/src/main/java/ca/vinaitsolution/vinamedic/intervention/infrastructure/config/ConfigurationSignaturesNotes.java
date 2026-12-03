package ca.vinaitsolution.vinamedic.intervention.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DefinirSignatureNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.port.CachetPdf;
import ca.vinaitsolution.vinamedic.intervention.application.port.DisponibiliteSignature;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.SignataireCmsPdf;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.adaptateur.CachetPdfAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesCertificatsNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesSignatureNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesVinaSign;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.MagasinCertificats;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.ScelleurNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.SignataireCmsEtablissement;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementCertificatAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementEd25519Adaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementParStrategieAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign.ClientVinaSign;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign.JetonsVinaSign;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign.RegistreVinaSign;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign.SignataireCmsVinaSign;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign.VerificateurCmsVinaSign;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign.adaptateur.ScellementVinaSignAdaptateur;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.util.List;

/**
 * Signature des notes (ADR 0054, ADR 0061, ADR 0062) : sceau de la plateforme, cachet de l'établissement, cachet VinaSign ; registre
 * des scelleurs (une stratégie de plus = un bean de plus) et registre des signataires CMS du PDF.
 */
@Configuration
public class ConfigurationSignaturesNotes {

    /** Clé du coffre exigée hors développement local et essais (ADR 0054). */
    @Bean
    ScellementEd25519Adaptateur scellementPlateforme(ProprietesSignatureNotes proprietes, Environment environnement) {
        return estDeveloppement(environnement) ? ScellementEd25519Adaptateur.depuis(proprietes) : ScellementEd25519Adaptateur.exige(proprietes);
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

    /** Applications VinaSign des tenants lues du coffre au démarrage ; HTTPS exigé hors développement local et essais. */
    @Bean
    RegistreVinaSign registreVinaSign(ProprietesVinaSign proprietes, Environment environnement) {
        return RegistreVinaSign.lire(proprietes, !estDeveloppement(environnement));
    }

    /** Délais bornés, redirections refusées (SSRF) : seul le serveur déclaré est joint. */
    @Bean
    ClientVinaSign clientVinaSign(RegistreVinaSign registre, ProprietesVinaSign proprietes, Horloge horloge,
                                  GenerateurIdentifiant identifiants) {
        JdkClientHttpRequestFactory fabrique = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(proprietes.delai())
                .followRedirects(HttpClient.Redirect.NEVER).build());
        fabrique.setReadTimeout(proprietes.delai());
        RestClient http = RestClient.builder().requestFactory(fabrique).build();
        return new ClientVinaSign(registre, new JetonsVinaSign(registre, http, horloge, identifiants),
                new VerificateurCmsVinaSign(registre.ancres()), http);
    }

    @Bean
    ScellementVinaSignAdaptateur scellementVinaSign(RegistreVinaSign registre, ClientVinaSign client) {
        return new ScellementVinaSignAdaptateur(registre, client, new VerificateurCmsVinaSign(registre.ancres()));
    }

    @Bean
    ScellementParStrategieAdaptateur scellementNotes(List<ScelleurNotes> scelleurs, ParametresNotesRepository parametres) {
        return new ScellementParStrategieAdaptateur(scelleurs, parametres);
    }

    @Bean
    SignataireCmsEtablissement signataireCmsEtablissement(ScellementCertificatAdaptateur etablissement) {
        return new SignataireCmsEtablissement(etablissement);
    }

    @Bean
    SignataireCmsVinaSign signataireCmsVinaSign(RegistreVinaSign registre, ClientVinaSign client) {
        return new SignataireCmsVinaSign(registre, client);
    }

    @Bean
    CachetPdf cachetPdf(List<SignataireCmsPdf> signataires, ParametresNotesRepository parametres, Horloge horloge) {
        return new CachetPdfAdaptateur(signataires, parametres, horloge);
    }

    @Bean
    DefinirSignatureNotesGestionnaire definirSignatureNotesGestionnaire(ParametresNotesRepository parametres,
                                                                        DisponibiliteSignature disponibilite) {
        return new DefinirSignatureNotesGestionnaire(parametres, disponibilite);
    }

    private static boolean estDeveloppement(Environment environnement) {
        return environnement.matchesProfiles("local", "test");
    }
}
