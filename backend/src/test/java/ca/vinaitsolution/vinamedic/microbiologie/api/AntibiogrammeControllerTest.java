package ca.vinaitsolution.vinamedic.microbiologie.api;

import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-05 de bout en bout sur PostgreSQL réel : jeu de messages Softmic de référence reçu par l'API de réception, antibiogrammes
 * lus sur la fiche de l'usager (CA-1 à CA-7) ; contrôles d'accès (403), d'isolation (404) et de saisie (400).
 */
class AntibiogrammeControllerTest extends IntegrationPostgres {

    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String RECEPTION = "/api/v1/integration/connecteurs/SOFTMIC-HULL/messages";
    private final UUID locataire = UUID.randomUUID();
    private final UUID autreLocataire = UUID.randomUUID();
    private final String administrateur = administrateur(locataire);
    private final String moteur = Jetons.porteur(locataire, "integration.recevoir");
    private String antibiotiques;
    private String vanco;
    private String sarm;

    @BeforeEach
    void configurerLeTenant() throws Exception {
        configurer(administrateur);
        activerLaMicrobiologie(locataire);
    }

    @Test
    void doitCreerLAntibiogrammeDuMessagePreliminaire() throws Exception {
        // Arrange
        recevoir(moteur, message("01-culture-preliminaire.hl7")).andExpect(jsonPath("$.statut").value("TRAITE"));

        // Act
        ResultActions reponse = antibiogrammes(administrateur, patient());

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].identifiantSource").value("L-1"))
                .andExpect(jsonPath("$.elements[0].numeroIsolat").value("1"))
                .andExpect(jsonPath("$.elements[0].versions", hasSize(1)))
                .andExpect(jsonPath("$.elements[0].versions[0].statut").value("PRELIMINAIRE"))
                .andExpect(jsonPath("$.elements[0].versions[0].organisme.id").value(sarm))
                .andExpect(jsonPath("$.elements[0].versions[0].organisme.code").value("SARM"))
                .andExpect(jsonPath("$.elements[0].versions[0].preleveLe").value("2026-11-02T07:00:00"))
                .andExpect(jsonPath("$.elements[0].versions[0].sensibilites", hasSize(3)))
                .andExpect(jsonPath("$.elements[0].versions[0].sensibilites[0].antimicrobien.code").value("PIP-TAZO"))
                .andExpect(jsonPath("$.elements[0].versions[0].sensibilites[0].antimicrobien.abreviation").value("P/T"))
                .andExpect(jsonPath("$.elements[0].versions[0].sensibilites[0].interpretation").value("S"))
                .andExpect(jsonPath("$.elements[0].versions[0].sensibilites[0].valeur").value("<=8"))
                .andExpect(jsonPath("$.elements[0].versions[0].sensibilites[0].unite").value("mg/L"))
                .andExpect(jsonPath("$.elements[0].versions[0].sensibilites[0].methode").value("MIC"))
                .andExpect(jsonPath("$.elements[0].versions[0].sensibilites[2].interpretation").value("R"));
    }

    @Test
    void doitConserverLaVersionPreliminaireApresLeFinal() throws Exception {
        // Arrange
        recevoir(moteur, message("01-culture-preliminaire.hl7"));
        recevoir(moteur, message("02-culture-finale.hl7")).andExpect(jsonPath("$.statut").value("TRAITE"));

        // Act
        ResultActions reponse = antibiogrammes(administrateur, patient());

        // Assert
        reponse.andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements", hasSize(2)))
                .andExpect(jsonPath("$.elements[?(@.numeroIsolat == '1')].versions[0].statut").value("PRELIMINAIRE"))
                .andExpect(jsonPath("$.elements[?(@.numeroIsolat == '1')].versions[0].sensibilites[1].interpretation").value("S"))
                .andExpect(jsonPath("$.elements[?(@.numeroIsolat == '1')].versions[1].statut").value("FINAL"))
                .andExpect(jsonPath("$.elements[?(@.numeroIsolat == '1')].versions[1].sensibilites[1].interpretation").value("I"))
                .andExpect(jsonPath("$.elements[?(@.numeroIsolat == '2')].versions[0].organisme.code").value("ERV"));
    }

    @Test
    void doitAjouterLaCorrectionSansRienEffacer() throws Exception {
        // Arrange
        recevoir(moteur, message("01-culture-preliminaire.hl7"));
        recevoir(moteur, message("02-culture-finale.hl7"));
        recevoir(moteur, message("03-correction.hl7")).andExpect(jsonPath("$.statut").value("TRAITE"));

        // Act
        ResultActions reponse = antibiogrammes(administrateur, patient());

        // Assert
        reponse.andExpect(jsonPath("$.elements[?(@.numeroIsolat == '1')].versions[0].statut").value("PRELIMINAIRE"))
                .andExpect(jsonPath("$.elements[?(@.numeroIsolat == '1')].versions[1].statut").value("FINAL"))
                .andExpect(jsonPath("$.elements[?(@.numeroIsolat == '1')].versions[2].statut").value("CORRIGE"))
                .andExpect(jsonPath("$.elements[?(@.numeroIsolat == '1')].versions[2].sensibilites[1].interpretation").value("S"));
    }

    @Test
    void doitAcquitterUnDoublonSansRetraitement() throws Exception {
        // Arrange
        recevoir(moteur, message("01-culture-preliminaire.hl7"));

        // Act
        ResultActions doublon = recevoir(moteur, message("01-culture-preliminaire.hl7"));

        // Assert
        doublon.andExpect(jsonPath("$.doublon").value(true)).andExpect(jsonPath("$.statut").value("TRAITE"));
        antibiogrammes(administrateur, patient()).andExpect(jsonPath("$.elements[0].versions", hasSize(1)));
    }

    @Test
    void doitRattacherLesSensibilitesDUnObrEnfantALIsolatParent() throws Exception {
        // Arrange
        recevoir(moteur, message("04-obr-enfant.hl7")).andExpect(jsonPath("$.statut").value("TRAITE"));

        // Act
        ResultActions reponse = antibiogrammes(administrateur, patient());

        // Assert
        reponse.andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].identifiantSource").value("L-2"))
                .andExpect(jsonPath("$.elements[0].numeroIsolat").value("1"))
                .andExpect(jsonPath("$.elements[0].versions[0].sensibilites[1].methode").value("KB"));
    }

    @Test
    void doitMettreEnQuarantaineUnAntibiotiqueSansCorrespondancePuisLeRejouer() throws Exception {
        // Arrange
        recevoir(moteur, message("05-antibiotique-sans-correspondance.hl7"))
                .andExpect(jsonPath("$.statut").value("EXCEPTION"))
                .andExpect(jsonPath("$.motif").value("microbiologie.correspondance.antibiotique-absente"));
        correspondance(administrateur, antibiotiques, "XYZ", vanco);

        // Act
        ResultActions rejeu = recevoir(moteur, message("05-antibiotique-sans-correspondance.hl7"));

        // Assert
        rejeu.andExpect(jsonPath("$.statut").value("TRAITE")).andExpect(jsonPath("$.doublon").value(false));
        antibiogrammes(administrateur, patient()).andExpect(jsonPath("$.elements[0].identifiantSource").value("L-3"));
    }

    @Test
    void doitAnnulerToutLeMessageEnQuarantaine() throws Exception {
        // Arrange
        String brut = message("05-antibiotique-sans-correspondance.hl7");

        // Act
        ResultActions reponse = recevoir(moteur, brut);

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("EXCEPTION"));
        lire(administrateur, "/api/v1/integration/exceptions").andExpect(jsonPath("$.elements[0].motif")
                .value("microbiologie.correspondance.antibiotique-absente"));
    }

    @Test
    void doitIgnorerUneCategorieHorsDeLaNormeSIR() throws Exception {
        // Arrange
        recevoir(moteur, message("01-culture-preliminaire.hl7").replace("||S|||P", "||SDD|||P"))
                .andExpect(jsonPath("$.statut").value("TRAITE"));

        // Act
        ResultActions reponse = antibiogrammes(administrateur, patient());

        // Assert
        reponse.andExpect(jsonPath("$.elements[0].versions[0].sensibilites", hasSize(1)))
                .andExpect(jsonPath("$.elements[0].versions[0].sensibilites[0].antimicrobien.code").value("MERO"));
    }

    @Test
    void doitTraiterCommeAvantLaCultureDUnTenantSansLaMicrobiologie() throws Exception {
        // Arrange
        String autre = administrateur(autreLocataire);
        configurer(autre);

        // Act
        ResultActions reponse = recevoir(Jetons.porteur(autreLocataire, "integration.recevoir"),
                message("01-culture-preliminaire.hl7"));

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("TRAITE")).andExpect(jsonPath("$.doublon").value(false));
        lire(autre, "/api/v1/patients/" + patient(autre) + "/resultats").andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].versions[0].statut").value("PRELIMINAIRE"));
    }

    @Test
    void doitGarderLeStatutPropreDeLObrEnfant() throws Exception {
        // Arrange
        String brut = message("04-obr-enfant.hl7").replace("||F|11475-1^1^MRSA", "||P|11475-1^1^MRSA");

        // Act
        recevoir(moteur, brut).andExpect(jsonPath("$.statut").value("TRAITE"));

        // Assert
        antibiogrammes(administrateur, patient()).andExpect(jsonPath("$.elements[0].versions[0].statut").value("PRELIMINAIRE"));
    }

    @Test
    void doitMettreEnQuarantaineUneSensibiliteDUnIsolatSansOrganisme() throws Exception {
        // Arrange
        String brut = message("01-culture-preliminaire.hl7").replace("PTZ^Antibiotique^L|1|", "PTZ^Antibiotique^L|9|");

        // Act
        ResultActions reponse = recevoir(moteur, brut);

        // Assert
        reponse.andExpect(jsonPath("$.motif").value("microbiologie.isolat.organisme-inconnu"));
    }

    @Test
    void doitMettreEnQuarantaineSansCatalogueDesAntibiotiquesDesigne() throws Exception {
        // Arrange
        envoyer(administrateur, "/api/v1/referentiels/designations", "{\"role\": \"microbiologie.antibiotiques\"}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = recevoir(moteur, message("01-culture-preliminaire.hl7"));

        // Assert
        reponse.andExpect(jsonPath("$.motif").value("microbiologie.parametres.incomplets"));
    }

    @Test
    void doitTenirPourIntrouvableLUsagerDUnAutreTenant() throws Exception {
        // Arrange
        recevoir(moteur, message("01-culture-preliminaire.hl7"));
        String autre = administrateur(autreLocataire);
        activerLaMicrobiologie(autreLocataire);

        // Act
        ResultActions reponse = antibiogrammes(autre, patient());

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("microbiologie.patient-introuvable"));
    }

    @Test
    void doitReserverLaLectureALaPermissionMicrobiologie() throws Exception {
        // Act
        ResultActions reponse = antibiogrammes(Jetons.porteur(locataire, "patient.lire", "laboratoire.lire"),
                UUID.randomUUID().toString());

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "{0}={1}")
    @CsvSource({"taille,0,commun.pagination.taille-invalide", "taille,101,commun.pagination.taille-invalide",
            "page,0,commun.pagination.page-invalide"})
    void doitBornerLaPagination(String parametre, String valeur, String code) throws Exception {
        // Act
        ResultActions reponse = lire(administrateur, "/api/v1/patients/" + UUID.randomUUID() + "/antibiogrammes?" + parametre
                + "=" + valeur);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value(parametre))
                .andExpect(jsonPath("$.erreurs[0].code").value(code));
    }

    @ParameterizedTest
    @ValueSource(strings = {"01-culture-preliminaire.hl7", "02-culture-finale.hl7", "04-obr-enfant.hl7"})
    void doitAccepterChaqueMessageDuJeuSoftmic(String fichier) throws Exception {
        // Act
        ResultActions reponse = recevoir(moteur, message(fichier));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("TRAITE"));
    }

    private static String administrateur(UUID tenant) {
        return Jetons.porteur(tenant, "integration.lire", "integration.administrer", "referentiel.lire",
                "referentiel.administrer", "organisation.lire", "organisation.administrer", "patient.lire", "patient.creer",
                "parcours.lire", "laboratoire.lire", "laboratoire.administrer", "pharmacie.lire", "pharmacie.administrer",
                "microbiologie.lire");
    }

    /** Connecteur SOFTMIC-HULL (SIL-P), catalogues, correspondances, paramètres du laboratoire, antimicrobiens, désignation. */
    private void configurer(String jeton) throws Exception {
        envoyer(jeton, "/api/v1/referentiels/types-identifiant", "{\"code\": \"DOSSIER\", \"libelles\": {\"fr-CA\": \"Dossier\"}, "
                + "\"portee\": \"INSTALLATION\", \"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", "
                + "\"caracteresVisibles\": 2, \"estUnique\": true, \"exigeMotifDemasquage\": false}");
        String installation = idCree(envoyer(jeton, "/api/v1/installations",
                "{\"code\": \"HULL\", \"nom\": \"Hôpital de Hull\", \"activeDu\": \"2020-01-01\"}"));
        idCree(envoyer(jeton, "/api/v1/integration/connecteurs", "{\"code\": \"SOFTMIC-HULL\", \"nom\": \"Softmic Hull\", "
                + "\"systemeSource\": \"SIL-P\", \"installationId\": \"" + installation + "\", \"typeDossier\": \"DOSSIER\"}"));
        String specimens = catalogue(jeton, "type-specimen");
        String organismes = catalogue(jeton, "organisme");
        valeur(jeton, specimens, "HEMOC", "BC");
        sarm = valeur(jeton, organismes, "SARM", "MRSA");
        valeur(jeton, organismes, "ERV", "VRE");
        envoyer(jeton, "/api/v1/laboratoire/parametres", "{\"catalogueSpecimensId\": \"" + specimens
                + "\", \"catalogueOrganismesId\": \"" + organismes + "\", \"codesObservationOrganisme\": [\"11475-1\"]}")
                .andExpect(status().isNoContent());
        antibiotiques = catalogue(jeton, "antibiotique");
        for (String[] antibiotique : List.of(new String[]{"PIP-TAZO", "PTZ", "J01CR05", "P/T"},
                new String[]{"VANCO", "VAN", "J01XA01", "VANCO"}, new String[]{"MERO", "MEM", "J01DH02", "MERO"})) {
            idCree(envoyer(jeton, "/api/v1/pharmacie/antimicrobiens", "{\"code\": \"" + antibiotique[0] + "\", \"libelles\": "
                    + "{\"fr-CA\": \"" + antibiotique[0] + "\"}, \"abreviation\": \"" + antibiotique[3] + "\", \"codeAtc\": \""
                    + antibiotique[2] + "\"}"));
            String valeur = valeur(jeton, antibiotiques, antibiotique[0], antibiotique[1]);
            vanco = "VANCO".equals(antibiotique[0]) ? valeur : vanco;
        }
        envoyer(jeton, "/api/v1/referentiels/designations", "{\"role\": \"microbiologie.antibiotiques\", \"catalogueId\": \""
                + antibiotiques + "\"}").andExpect(status().isNoContent());
    }

    private String catalogue(String jeton, String code) throws Exception {
        return idCree(envoyer(jeton, CATALOGUES, "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}}"));
    }

    /** Valeur du catalogue et sa correspondance depuis le code du SIL-P. */
    private String valeur(String jeton, String catalogue, String code, String codeSource) throws Exception {
        String valeur = idCree(envoyer(jeton, CATALOGUES + "/" + catalogue + "/valeurs", "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"ordre\": 1, \"effetDu\": \"2020-01-01\"}"));
        correspondance(jeton, catalogue, codeSource, valeur);
        return valeur;
    }

    private void correspondance(String jeton, String catalogue, String codeSource, String valeur) throws Exception {
        idCree(envoyer(jeton, CATALOGUES + "/" + catalogue + "/correspondances", "{\"systemeSource\": \"SIL-P\", \"codeSource\": \""
                + codeSource + "\", \"valeurId\": \"" + valeur + "\", \"effetDu\": \"2020-01-01\"}"));
    }

    private static String message(String fichier) throws IOException {
        try (InputStream flux = AntibiogrammeControllerTest.class.getResourceAsStream("/hl7/softmic/" + fichier)) {
            return new String(flux.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private ResultActions recevoir(String jeton, String contenu) throws Exception {
        return mvc.perform(post(RECEPTION).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.TEXT_PLAIN)
                .content(contenu));
    }

    private ResultActions antibiogrammes(String jeton, String patient) throws Exception {
        return lire(jeton, "/api/v1/patients/" + patient + "/antibiogrammes");
    }

    private String patient() throws Exception {
        return patient(administrateur);
    }

    /** L'opérateur de la plateforme active la microbiologie du tenant (inactive par défaut, ADR 0043). */
    private void activerLaMicrobiologie(UUID tenant) throws Exception {
        mvc.perform(post("/api/v1/plateforme/locataires/" + tenant + "/modules").header(HttpHeaders.AUTHORIZATION,
                Jetons.porteurPlateforme("plateforme.locataires.lire", "plateforme.locataires.administrer"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"inactifs\": []}")).andExpect(status().isNoContent());
    }

    private String patient(String jeton) throws Exception {
        String page = envoyer(jeton, "/api/v1/patients/recherches", "{\"identifiant\": {\"codeType\": \"DOSSIER\", "
                + "\"valeur\": \"H-123\"}}").andReturn().getResponse().getContentAsString();
        List<String> ids = JsonPath.read(page, "$.elements[*].id");
        return ids.getFirst();
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
