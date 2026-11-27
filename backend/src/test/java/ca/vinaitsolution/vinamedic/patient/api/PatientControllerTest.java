package ca.vinaitsolution.vinamedic.patient.api;

import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** ST-13 de bout en bout sur PostgreSQL réel : critères CA-1 à CA-7 et CA-T de la fiche du récit. */
class PatientControllerTest extends IntegrationPostgres {

    private static final String TYPES = "/api/v1/referentiels/types-identifiant";
    private static final String PATIENTS = "/api/v1/patients";
    private static final String NAS_VALIDE = "046 454 286";

    private final UUID locataire = UUID.randomUUID();
    private final String conseillere = Jetons.porteur(locataire, "patient.lire", "patient.creer",
            "patient.identifiant.demasquer");
    private String typeNas;

    @BeforeEach
    void configurerLesTypesDuTenant() throws Exception {
        String administrateur = Jetons.porteur(locataire, "referentiel.administrer");
        typeNas = creerType(administrateur, """
                {"code": "NAS", "libelles": {"fr-CA": "NAS"}, "portee": "LOCATAIRE", "algorithmeValidation": "LUHN",
                 "sensibilite": "ELEVEE", "caracteresVisibles": 3, "estUnique": true, "exigeMotifDemasquage": true}""");
        mvc.perform(post(TYPES + "/" + typeNas + "/activation").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"justification\": \"Programme provincial exigeant\"}"))
                .andExpect(status().isNoContent());
        creerType(administrateur, """
                {"code": "DOSSIER", "libelles": {"fr-CA": "Dossier"}, "portee": "INSTALLATION",
                 "algorithmeValidation": "AUCUNE", "sensibilite": "MODEREE", "caracteresVisibles": 2,
                 "estUnique": true, "exigeMotifDemasquage": false}""");
    }

    @Test
    void doitRefuserUnNasDontLaCleDeLuhnEstFausse() throws Exception {
        // Act
        ResultActions reponse = creer("Tremblay", "{\"codeType\": \"NAS\", \"valeur\": \"046 454 287\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("identifiants[0].valeur"))
                .andExpect(jsonPath("$.erreurs[0].code").value("referentiel.identifiant.valeur-invalide"));
    }

    @Test
    void doitAfficherLaFicheAvecLeNasMasqueSansJamaisRenvoyerLaValeur() throws Exception {
        // Arrange
        String id = idCree(creer("Tremblay", nas(NAS_VALIDE)));

        // Act
        ResultActions reponse = mvc.perform(get(PATIENTS + "/" + id).header(HttpHeaders.AUTHORIZATION, conseillere));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.etatIdentite").value("PROVISOIRE"))
                .andExpect(jsonPath("$.identifiants[0].typeIdentifiantId").value(typeNas))
                .andExpect(jsonPath("$.identifiants[0].valeurMasquee").value("••••••286"))
                .andExpect(content().string(not(containsString("046454286"))));
    }

    @Test
    void doitRefuserUnNasDejaAttribueAUnAutrePatient() throws Exception {
        // Arrange
        creer("Tremblay", nas(NAS_VALIDE)).andExpect(status().isCreated());

        // Act
        ResultActions reponse = creer("Gagnon", nas("046-454-286"));

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("patient.identifiant.deja-attribue"));
    }

    @Test
    void doitRefuserDeuxIdentifiantsDuMemeTypePourUnPatient() throws Exception {
        // Act
        ResultActions reponse = creer("Tremblay", nas(NAS_VALIDE) + ", " + nas("130 692 544"));

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("patient.identifiant.en-double"));
    }

    @Test
    void doitExigerLInstallationPourUnNumeroDeDossier() throws Exception {
        // Act
        ResultActions reponse = creer("Tremblay", "{\"codeType\": \"DOSSIER\", \"valeur\": \"H-123\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("identifiants[0].installation"));
    }

    @Test
    void doitRefuserUneInstallationInconnueDuTenant() throws Exception {
        // Act
        ResultActions reponse = creer("Tremblay", dossier(UUID.randomUUID().toString()));

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("identifiants[0].installation"))
                .andExpect(jsonPath("$.erreurs[0].code").value("patient.identifiant.installation-inconnue"));
    }

    @Test
    void doitRefuserUneInstallationFermee() throws Exception {
        // Arrange
        String installation = installation();
        mvc.perform(post("/api/v1/installations/" + installation + "/fermeture")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "organisation.administrer"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"date\": \"2026-01-01\"}"))
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = creer("Tremblay", dossier(installation));

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("patient.identifiant.installation-inconnue"));
    }

    @Test
    void doitAccepterUnNumeroDeDossierDansUneInstallationActive() throws Exception {
        // Arrange
        String installation = installation();

        // Act
        ResultActions reponse = creer("Tremblay", dossier(installation));

        // Assert
        reponse.andExpect(status().isCreated());
    }

    @Test
    void doitRetrouverUnPatientParLaValeurExacteDeSonNas() throws Exception {
        // Arrange
        String id = idCree(creer("Tremblay", nas(NAS_VALIDE)));
        creer("Gagnon", nas("130 692 544")).andExpect(status().isCreated());

        // Act
        ResultActions reponse = rechercher("{\"identifiant\": {\"codeType\": \"NAS\", \"valeur\": \"046-454-286\"}}",
                conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].id").value(id));
    }

    @Test
    void doitRechercherParPrefixeDuNomSansTenirCompteDesAccents() throws Exception {
        // Arrange
        creer("Bélanger", nas(NAS_VALIDE)).andExpect(status().isCreated());
        creer("Gagnon", nas("130 692 544")).andExpect(status().isCreated());

        // Act
        ResultActions reponse = rechercher("{\"nom\": \"bel\", \"taille\": 10, \"tri\": \"-nom\"}", conseillere);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.elements", hasSize(1)))
                .andExpect(jsonPath("$.elements[0].nom").value("Bélanger"))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void doitDemasquerAvecUnMotifEtConsignerLaConsultation() throws Exception {
        // Arrange
        String id = idCree(creer("Tremblay", nas(NAS_VALIDE)));
        String identifiant = identifiantDe(id);

        // Act
        ResultActions reponse = mvc.perform(post(PATIENTS + "/" + id + "/identifiants/" + identifiant + "/demasquage")
                .header(HttpHeaders.AUTHORIZATION, conseillere).contentType(MediaType.APPLICATION_JSON)
                .content("{\"motif\": \"Déclaration SI-SPIN du cas\"}"));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.valeur").value("046454286"));
        Map<String, Object> consultation = proprietaire().sql("SELECT acteur, nature, motif "
                + "FROM audit.consultation_sensible WHERE locataire_id = ? AND element_id = ?")
                .params(locataire, UUID.fromString(identifiant)).query().singleRow();
        assertThat(consultation).containsEntry("acteur",
                        Jetons.sujet("patient.lire", "patient.creer", "patient.identifiant.demasquer"))
                .containsEntry("nature", "DEMASQUAGE_IDENTIFIANT").containsEntry("motif", "Déclaration SI-SPIN du cas");
    }

    @Test
    void doitExigerUnMotifPourDemasquerLeNas() throws Exception {
        // Arrange
        String id = idCree(creer("Tremblay", nas(NAS_VALIDE)));
        String identifiant = identifiantDe(id);

        // Act
        ResultActions reponse = mvc.perform(post(PATIENTS + "/" + id + "/identifiants/" + identifiant + "/demasquage")
                .header(HttpHeaders.AUTHORIZATION, conseillere));

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("patient.demasquage.motif-requis"));
    }

    @Test
    void doitRefuserLeDemasquageSansLaPermissionEtNeRienConsigner() throws Exception {
        // Arrange
        String id = idCree(creer("Tremblay", nas(NAS_VALIDE)));
        String identifiant = identifiantDe(id);
        String lecteur = Jetons.porteur(locataire, "patient.lire");

        // Act
        ResultActions reponse = mvc.perform(post(PATIENTS + "/" + id + "/identifiants/" + identifiant + "/demasquage")
                .header(HttpHeaders.AUTHORIZATION, lecteur).contentType(MediaType.APPLICATION_JSON)
                .content("{\"motif\": \"Curiosité\"}"));

        // Assert
        reponse.andExpect(status().isForbidden());
        assertThat(proprietaire().sql("SELECT count(*) FROM audit.consultation_sensible WHERE element_id = ?")
                .param(UUID.fromString(identifiant)).query(Long.class).single()).isZero();
    }

    @Test
    void doitIsolerLaFicheDUnAutreTenant() throws Exception {
        // Arrange
        String id = idCree(creer("Tremblay", nas(NAS_VALIDE)));
        String autreTenant = Jetons.porteur(UUID.randomUUID(), "patient.lire");

        // Act
        ResultActions reponse = mvc.perform(get(PATIENTS + "/" + id).header(HttpHeaders.AUTHORIZATION, autreTenant));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("patient.introuvable"));
    }

    @Test
    void doitIsolerLeDemasquageDUnAutreTenant() throws Exception {
        // Arrange
        String id = idCree(creer("Tremblay", nas(NAS_VALIDE)));
        String identifiant = identifiantDe(id);
        String autreTenant = Jetons.porteur(UUID.randomUUID(), "patient.identifiant.demasquer");

        // Act
        ResultActions reponse = mvc.perform(post(PATIENTS + "/" + id + "/identifiants/" + identifiant + "/demasquage")
                .header(HttpHeaders.AUTHORIZATION, autreTenant).contentType(MediaType.APPLICATION_JSON)
                .content("{\"motif\": \"Tentative hors tenant\"}"));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitNeRienTrouverDuNasDUnAutreTenant() throws Exception {
        // Arrange
        creer("Tremblay", nas(NAS_VALIDE)).andExpect(status().isCreated());
        String autreTenant = Jetons.porteur(UUID.randomUUID(), "patient.lire");

        // Act
        ResultActions reponse = rechercher("{\"identifiant\": {\"codeType\": \"NAS\", \"valeur\": \"046454286\"}}",
                autreTenant);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRefuserUnTriHorsListeBlanche() throws Exception {
        // Act
        ResultActions reponse = rechercher("{\"tri\": \"nom_normalise; DROP TABLE patient.patient\"}", conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("tri"));
    }

    private ResultActions creer(String nom, String identifiants) throws Exception {
        return mvc.perform(post(PATIENTS).header(HttpHeaders.AUTHORIZATION, conseillere)
                .contentType(MediaType.APPLICATION_JSON).content("{\"nom\": \"" + nom + "\", \"prenom\": \"Jeanne\", "
                        + "\"dateNaissance\": \"1985-04-12\", \"identifiants\": [" + identifiants + "]}"));
    }

    private ResultActions rechercher(String corps, String jeton) throws Exception {
        return mvc.perform(post(PATIENTS + "/recherches").header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String dossier(String installation) {
        return "{\"codeType\": \"DOSSIER\", \"installationId\": \"" + installation + "\", \"valeur\": \"H-123\"}";
    }

    private String installation() throws Exception {
        return JsonPath.read(mvc.perform(post("/api/v1/installations")
                        .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "organisation.administrer"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\": \"HGAT\", \"nom\": \"Hôpital de Gatineau\", \"activeDu\": \"2020-01-01\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static String nas(String valeur) {
        return "{\"codeType\": \"NAS\", \"valeur\": \"" + valeur + "\"}";
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
                "$.id");
    }

    private String identifiantDe(String patient) throws Exception {
        String fiche = mvc.perform(get(PATIENTS + "/" + patient).header(HttpHeaders.AUTHORIZATION, conseillere))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(fiche, "$.identifiants[0].id");
    }

    private String creerType(String administrateur, String corps) throws Exception {
        String reponse = mvc.perform(post(TYPES).header(HttpHeaders.AUTHORIZATION, administrateur)
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(reponse, "$.id");
    }
}
