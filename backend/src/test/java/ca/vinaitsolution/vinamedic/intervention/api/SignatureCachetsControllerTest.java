package ca.vinaitsolution.vinamedic.intervention.api;

import ca.vinaitsolution.vinamedic.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.DonneesInterventionEssai;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.CertificatsEssai;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign.VinaSignEssai;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Cachets de bout en bout sur PostgreSQL réel. Certificat de l'établissement (VM-13d, ADR 0061) : remis au démarrage par le coffre
 * ({@code vinamedic.notes.certificats}), décrit sans sa clé ; sous {@code ETABLISSEMENT}, la note signée est scellée par ce certificat,
 * se vérifie intacte et s'imprime en PDF PAdES. Cachet VinaSign (VM-13e, ADR 0062) : application du tenant au coffre
 * ({@code vinamedic.notes.vinasign}), doublure HTTP de VinaSign ; sous {@code VINASIGN}, la note est cachetée et horodatée, se vérifie
 * hors ligne et s'imprime en PDF PAdES ; VinaSign en panne : 503 sans signature. Un tenant sans certificat ou sans application ne peut
 * pas choisir la stratégie ; une stratégie inconnue est refusée sur son champ ; le choix est réservé à l'administration des notes.
 */
class SignatureCachetsControllerTest extends IntegrationPostgres {

    private static final String PARAMETRES = "/api/v1/intervention/parametres-notes";
    private static final String NOTES = "/api/v1/intervention/notes";
    private static final String BON = "Hopital-2026";
    private static final String[] PERMISSIONS = {"intervention.lire", "intervention.creer", "intervention.modele.administrer",
            "intervention.note.rediger", "intervention.note.signer", "intervention.note.imprimer"};
    /** Seul tenant muni d'un certificat, déclaré au coffre avant le démarrage du contexte. */
    private static final UUID CERTIFIE = UUID.randomUUID();
    /** Seul tenant muni d'une application VinaSign, déclarée au coffre avant le démarrage du contexte. */
    private static final UUID VINASIGNE = UUID.randomUUID();
    /** Second tenant muni d'une application VinaSign, pour la panne. */
    private static final UUID VINASIGNE_EN_PANNE = UUID.randomUUID();
    private static final VinaSignEssai VINASIGN = VinaSignEssai.demarrer();

    private final UUID locataire = UUID.randomUUID();
    private final UUID patient = UUID.randomUUID();
    private final String pharmacienne = Jetons.porteur(CERTIFIE, PERMISSIONS);
    private final String pharmacienneVinaSign = Jetons.porteur(VINASIGNE, PERMISSIONS);
    private final String administratrice = Jetons.porteur(locataire, "intervention.modele.administrer");
    private final String lectrice = Jetons.porteur(locataire, "intervention.lire");

    @Autowired
    private HachageMotDePasse hachage;

    @DynamicPropertySource
    static void coffre(DynamicPropertyRegistry registre) {
        registre.add("vinamedic.notes.certificats", () -> {
            try {
                return CertificatsEssai.generer(Files.createTempDirectory("cachet"), "EC", "-1d", 30).coffre(CERTIFIE);
            } catch (IOException erreur) {
                throw new UncheckedIOException(erreur);
            }
        });
        registre.add("vinamedic.notes.vinasign.serveur", VINASIGN::serveur);
        registre.add("vinamedic.notes.vinasign.applications", () -> VINASIGN.applications(VINASIGNE, VINASIGNE_EN_PANNE));
        registre.add("vinamedic.notes.vinasign.ancres", VINASIGN::ancres);
    }

    @AfterAll
    static void arreterVinaSign() {
        VINASIGN.close();
    }

    @AfterEach
    void retablirVinaSign() {
        VINASIGN.mode(VinaSignEssai.Mode.NORMAL);
    }

    /** Comptes et catalogues d'un tenant qui signe : un seul essai par tenant l'emploie. */
    private void preparer(UUID tenant) {
        DonneesInterventionEssai donnees = new DonneesInterventionEssai(proprietaire(), tenant);
        donnees.usager(patient);
        donnees.catalogues();
        donnees.typesDocuments();
        String sujet = Jetons.sujet(PERMISSIONS);
        proprietaire().sql("INSERT INTO identite.compte_local (locataire_id, utilisateur_id, courriel, empreinte_mot_de_passe) "
                + "VALUES (:t::uuid, md5(:t || :s)::uuid, 'pharm@cisss.qc.ca', :e)").param("t", tenant.toString()).param("s", sujet)
                .param("e", hachage.hacher(new MotDePasse(BON)).valeur()).update();
        proprietaire().sql("INSERT INTO identite.parametres_connexion_locale (locataire_id, est_active, essais_maximum, "
                + "verrouillage_minutes, validite_lien_minutes, longueur_minimale) VALUES (:t, true, 5, 15, 15, 8)").param("t", tenant)
                .update();
        proprietaire().sql("INSERT INTO identite.plage_reseau_interne (locataire_id, id, plage, libelle) VALUES (:t, :i, '127.0.0.0/8', "
                + "'Machine locale')").param("t", tenant).param("i", UUID.randomUUID()).update();
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    /** Note générée d'un modèle, prête à signer. */
    private String noteGeneree(String pharmacienne) throws Exception {
        String modele = envoyer(post("/api/v1/intervention/modeles-notes"), pharmacienne, "{\"code\": \"REVISION\", \"libelles\": "
                + "{\"fr-CA\": \"Révision\"}, \"typeDocument\": \"NOTE-ATB\", \"corps\": \"Le {{date}} : {{type}}.\", \"estActif\": true}")
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader(HttpHeaders.LOCATION);
        String intervention = JsonPath.read(envoyer(post("/api/v1/intervention/interventions"), pharmacienne,
                "{\"patientId\": \"" + patient + "\", \"type\": \"DESESCALADE\", \"recommandation\": \"Passer à la ceftriaxone\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        String chemin = envoyer(post("/api/v1/intervention/interventions/" + intervention + "/notes"), pharmacienne,
                "{\"modeleId\": \"" + modele.substring(modele.lastIndexOf('/') + 1) + "\"}").andExpect(status().isCreated()).andReturn()
                .getResponse().getHeader(HttpHeaders.LOCATION);
        return chemin.substring(chemin.lastIndexOf('/') + 1);
    }

    @Test
    void doitScellerParLeCertificatDeLEtablissementEtImprimerUnPdfSigne() throws Exception {
        // Arrange
        preparer(CERTIFIE);
        envoyer(put(PARAMETRES + "/signature"), pharmacienne, "{\"strategie\": \"ETABLISSEMENT\"}").andExpect(status().isNoContent());
        String note = noteGeneree(pharmacienne);

        // Act
        ResultActions signature = envoyer(post(NOTES + "/" + note + "/signature").header(HttpHeaders.IF_MATCH, "\"0\""), pharmacienne,
                "{\"motDePasse\": \"" + BON + "\"}");

        // Assert
        signature.andExpect(status().isNoContent());
        lire(pharmacienne, PARAMETRES).andExpect(jsonPath("$.strategieSignature").value("ETABLISSEMENT"))
                .andExpect(jsonPath("$.certificatEtablissement.sujet").value(org.hamcrest.Matchers.containsString("CISSS")))
                .andExpect(jsonPath("$.certificatEtablissement.empreinte").value(org.hamcrest.Matchers.hasLength(32)));
        lire(pharmacienne, NOTES + "/" + note + "/verification").andExpect(jsonPath("$.statut").value("INTACTE"))
                .andExpect(jsonPath("$.signature.algorithme").value("SHA256withECDSA"));
        byte[] pdf = lire(pharmacienne, NOTES + "/" + note + "/pdf").andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsByteArray();
        assertThat(new String(pdf, StandardCharsets.ISO_8859_1)).contains("/ETSI.CAdES.detached", "/ByteRange");
    }

    @Test
    void doitRefuserLEtablissementPourUnTenantSansCertificat() throws Exception {
        // Act
        ResultActions choix = envoyer(put(PARAMETRES + "/signature"), administratrice, "{\"strategie\": \"ETABLISSEMENT\"}");

        // Assert
        choix.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("intervention.note.certificat-invalide"));
        lire(administratrice, PARAMETRES).andExpect(jsonPath("$.strategieSignature").value("PLATEFORME"))
                .andExpect(jsonPath("$.certificatEtablissement").doesNotExist());
    }

    @Test
    void doitNommerLeChampDUneStrategieInconnue() throws Exception {
        // Act
        ResultActions choix = envoyer(put(PARAMETRES + "/signature"), administratrice, "{\"strategie\": \"CARTE_A_PUCE\"}");

        // Assert
        choix.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("strategieSignature"))
                .andExpect(jsonPath("$.erreurs[0].code").value("intervention.signature.strategie-inconnue"));
    }

    @Test
    void doitReserverLeChoixALAdministrationDesNotes() throws Exception {
        // Act
        ResultActions choix = envoyer(put(PARAMETRES + "/signature"), lectrice, "{\"strategie\": \"PLATEFORME\"}");

        // Assert
        choix.andExpect(status().isForbidden());
    }

    @Test
    void doitCacheterParVinaSignVerifierHorsLigneEtImprimerUnPdfCachete() throws Exception {
        // Arrange
        preparer(VINASIGNE);
        envoyer(put(PARAMETRES + "/signature"), pharmacienneVinaSign, "{\"strategie\": \"VINASIGN\"}").andExpect(status().isNoContent());
        String note = noteGeneree(pharmacienneVinaSign);
        envoyer(post(NOTES + "/" + note + "/signature").header(HttpHeaders.IF_MATCH, "\"0\""), pharmacienneVinaSign,
                "{\"motDePasse\": \"" + BON + "\"}").andExpect(status().isNoContent());
        VINASIGN.mode(VinaSignEssai.Mode.PANNE);

        // Act
        ResultActions verification = lire(pharmacienneVinaSign, NOTES + "/" + note + "/verification");

        // Assert
        verification.andExpect(jsonPath("$.statut").value("INTACTE")).andExpect(jsonPath("$.signature.algorithme").value("CAdES-VinaSign"));
        lire(pharmacienneVinaSign, PARAMETRES).andExpect(jsonPath("$.strategieSignature").value("VINASIGN"))
                .andExpect(jsonPath("$.vinaSign.clientId").value(VinaSignEssai.CLIENT))
                .andExpect(jsonPath("$.vinaSign.serveur").value(VINASIGN.serveur()));
        VINASIGN.mode(VinaSignEssai.Mode.NORMAL);
        byte[] pdf = lire(pharmacienneVinaSign, NOTES + "/" + note + "/pdf").andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsByteArray();
        assertThat(new String(pdf, StandardCharsets.ISO_8859_1)).contains("/ETSI.CAdES.detached", "/ByteRange", "VinaSign");
    }

    @Test
    void doitRefuserTemporairementLaSignatureQuandVinaSignEstEnPanne() throws Exception {
        // Arrange
        String pharmacienneEnPanne = Jetons.porteur(VINASIGNE_EN_PANNE, PERMISSIONS);
        preparer(VINASIGNE_EN_PANNE);
        envoyer(put(PARAMETRES + "/signature"), pharmacienneEnPanne, "{\"strategie\": \"VINASIGN\"}").andExpect(status().isNoContent());
        String note = noteGeneree(pharmacienneEnPanne);
        VINASIGN.mode(VinaSignEssai.Mode.PANNE);

        // Act
        ResultActions signature = envoyer(post(NOTES + "/" + note + "/signature").header(HttpHeaders.IF_MATCH, "\"0\""),
                pharmacienneEnPanne, "{\"motDePasse\": \"" + BON + "\"}");

        // Assert
        signature.andExpect(status().isServiceUnavailable()).andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.code").value("intervention.note.vinasign-indisponible"));
        lire(pharmacienneEnPanne, NOTES + "/" + note + "/verification").andExpect(jsonPath("$.statut").value("NON_SIGNEE"));
    }

    @Test
    void doitRefuserVinaSignPourUnTenantSansApplication() throws Exception {
        // Act
        ResultActions choix = envoyer(put(PARAMETRES + "/signature"), administratrice, "{\"strategie\": \"VINASIGN\"}");

        // Assert
        choix.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("intervention.signature.vinasign-non-configure"));
        lire(administratrice, PARAMETRES).andExpect(jsonPath("$.vinaSign").doesNotExist());
    }
}
