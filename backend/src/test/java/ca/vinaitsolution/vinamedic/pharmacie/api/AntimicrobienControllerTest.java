package ca.vinaitsolution.vinamedic.pharmacie.api;

import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** VM-01 de bout en bout sur PostgreSQL réel : critères CA-1 à CA-6 de la fiche (docs/stories/VM-01.md). */
class AntimicrobienControllerTest extends IntegrationPostgres {

    private static final String ANTIMICROBIENS = "/api/v1/pharmacie/antimicrobiens";
    private static final String PIP_TAZO = "{\"code\": \"PIP-TAZO\", \"libelles\": {\"fr-CA\": \"Pipéracilline-tazobactam\", "
            + "\"en-CA\": \"Piperacillin-tazobactam\"}, \"abreviation\": \"PIP-TAZO\", \"codeAtc\": \"J01CR05\"}";
    private static final String DESCRIPTION = "{\"libelles\": {\"fr-CA\": \"Pipé-tazo\"}, \"abreviation\": \"P/T\", "
            + "\"codeAtc\": \"J01CR05\"}";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "pharmacie.lire", "pharmacie.administrer",
            "audit.configuration.lire");
    private final String lecteur = Jetons.porteur(locataire, "pharmacie.lire");
    private final String voisin = Jetons.porteur(UUID.randomUUID(), "pharmacie.lire", "pharmacie.administrer");

    @Test
    void doitCreerPuisListerUnAntimicrobienAvecSaClasseAtc() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = lire(lecteur, ANTIMICROBIENS);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].id").value(id))
                .andExpect(jsonPath("$.elements[0].code").value("PIP-TAZO"))
                .andExpect(jsonPath("$.elements[0].libelles['en-CA']").value("Piperacillin-tazobactam"))
                .andExpect(jsonPath("$.elements[0].abreviation").value("PIP-TAZO"))
                .andExpect(jsonPath("$.elements[0].classeAtc").value("J01CR"))
                .andExpect(jsonPath("$.elements[0].estSousSurveillance").value(false))
                .andExpect(jsonPath("$.elements[0].dddEnVigueur", hasSize(0)));
    }

    @Test
    void doitRepondre201AvecLEmplacementDeLAntimicrobienCree() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS), PIP_TAZO);

        // Assert
        String id = JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id");
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION, ANTIMICROBIENS + "/" + id));
    }

    @Test
    void doitRefuserUnCodeDejaUtiliseDansLeTenant() throws Exception {
        // Arrange
        cree();

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS), PIP_TAZO);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("pharmacie.antimicrobien.code-deja-utilise"));
    }

    @Test
    void doitModifierLaDescriptionEtLaJournaliser() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = envoyer(administrateur, put(ANTIMICROBIENS + "/" + id), DESCRIPTION);

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(lecteur, ANTIMICROBIENS).andExpect(jsonPath("$.elements[0].abreviation").value("P/T"))
                .andExpect(jsonPath("$.elements[0].libelles['en-CA']").doesNotExist());
        lire(administrateur, "/api/v1/audit/configuration")
                .andExpect(jsonPath("$.elements[0].domaine").value("pharmacie.antimicrobien.modifier"))
                .andExpect(jsonPath("$.elements[0].objet").value(id))
                .andExpect(jsonPath("$.elements[1].domaine").value("pharmacie.antimicrobien.creer"));
    }

    @Test
    void doitGarderLaDddAnterieureQuandUneRevisionEstDefinie() throws Exception {
        // Arrange
        String id = cree();
        envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/ddd"),
                "{\"voie\": \"IV\", \"quantite\": 14, \"unite\": \"g\", \"effetDu\": \"2019-01-01\"}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/ddd"),
                "{\"voie\": \"IV\", \"quantite\": 12.5, \"unite\": \"g\", \"effetDu\": \"2099-01-01\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(lecteur, ANTIMICROBIENS).andExpect(jsonPath("$.elements[0].historiqueDdd", hasSize(2)))
                .andExpect(jsonPath("$.elements[0].dddEnVigueur", hasSize(1)))
                .andExpect(jsonPath("$.elements[0].dddEnVigueur[0].quantite").value(14))
                .andExpect(jsonPath("$.elements[0].dddEnVigueur[0].effetDu").value("2019-01-01"));
    }

    @Test
    void doitRefuserUneSecondeDddDeLaMemeVoieALaMemeDate() throws Exception {
        // Arrange
        String id = cree();
        String ddd = "{\"voie\": \"IV\", \"quantite\": 14, \"unite\": \"g\", \"effetDu\": \"2019-01-01\"}";
        envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/ddd"), ddd).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/ddd"), ddd);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("pharmacie.ddd.deja-definie"));
    }

    @Test
    void doitPlacerSousSurveillancePuisLEnRetirerEnGardantLaPeriode() throws Exception {
        // Arrange
        String id = cree();
        envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance"), "{\"effetDu\": \"2020-01-01\"}")
                .andExpect(status().isNoContent());
        lire(lecteur, ANTIMICROBIENS).andExpect(jsonPath("$.elements[0].estSousSurveillance").value(true));

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance/retrait"),
                "{\"effetDu\": \"2021-01-01\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(lecteur, ANTIMICROBIENS).andExpect(jsonPath("$.elements[0].estSousSurveillance").value(false))
                .andExpect(jsonPath("$.elements[0].surveillances[0].debut").value("2020-01-01"))
                .andExpect(jsonPath("$.elements[0].surveillances[0].fin").value("2021-01-01"));
    }

    @Test
    void doitRefuserUnRetraitSansSurveillanceEnCours() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance/retrait"),
                "{\"effetDu\": \"2021-01-01\"}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("pharmacie.surveillance.absente"));
    }

    @ParameterizedTest(name = "{0} → 400 sur « {1} »")
    @CsvSource(delimiter = '|', value = {
            "{\"code\": \"pip\", \"libelles\": {\"fr-CA\": \"P\"}, \"abreviation\": \"P\", \"codeAtc\": \"J01CR05\"}|code|pharmacie.antimicrobien.code-invalide",
            "{\"code\": \"PIP\", \"libelles\": {\"en-CA\": \"P\"}, \"abreviation\": \"P\", \"codeAtc\": \"J01CR05\"}|libelles|pharmacie.libelles.francais-requis",
            "{\"code\": \"PIP\", \"libelles\": {\"fr-CA\": \"P\"}, \"codeAtc\": \"J01CR05\"}|abreviation|pharmacie.antimicrobien.abreviation-invalide",
            "{\"code\": \"PIP\", \"libelles\": {\"fr-CA\": \"P\"}, \"abreviation\": \"P\", \"codeAtc\": \"J01\"}|codeAtc|pharmacie.antimicrobien.atc-invalide"})
    void doitNommerLeChampRefuseALaCreation(String corps, String champ, String code) throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS), corps);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("commun.validation.invalide"))
                .andExpect(jsonPath("$.erreurs[0].champ").value(champ)).andExpect(jsonPath("$.erreurs[0].code").value(code));
    }

    @ParameterizedTest(name = "{0} → 400 sur « {1} »")
    @CsvSource(delimiter = '|', value = {
            "{\"voie\": \"IV\", \"quantite\": 0, \"unite\": \"g\", \"effetDu\": \"2019-01-01\"}|quantite",
            "{\"voie\": \"IV\", \"quantite\": 14, \"unite\": \"g\"}|effetDu",
            "{\"voie\": \"i v\", \"quantite\": 14, \"unite\": \"g\", \"effetDu\": \"2019-01-01\"}|voie"})
    void doitNommerLeChampRefuseDUneDdd(String corps, String champ) throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/ddd"), corps);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value(champ));
    }

    @Test
    void doitNommerLaDateManquanteDUneMiseSousSurveillance() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance"), "{}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("effetDu"))
                .andExpect(jsonPath("$.erreurs[0].code").value("commun.validation.requis"));
    }

    @Test
    void doitTenirPourIntrouvableLAntimicrobienDUnAutreTenant() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = envoyer(voisin, put(ANTIMICROBIENS + "/" + id), DESCRIPTION);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("pharmacie.antimicrobien.introuvable"));
        lire(voisin, ANTIMICROBIENS).andExpect(jsonPath("$.total").value(0));
    }

    @ParameterizedTest(name = "{0} {1} sans pharmacie.administrer → 403")
    @CsvSource({"POST,", "PUT,/00000000-0000-4000-8000-000000000001", "POST,/00000000-0000-4000-8000-000000000001/ddd",
            "POST,/00000000-0000-4000-8000-000000000001/surveillance",
            "POST,/00000000-0000-4000-8000-000000000001/surveillance/retrait"})
    void doitReserverLesEcrituresAuxAdministrateurs(String methode, String suite) throws Exception {
        // Arrange
        String chemin = ANTIMICROBIENS + (suite == null ? "" : suite);

        // Act
        ResultActions reponse = envoyer(lecteur, methode.equals("PUT") ? put(chemin) : post(chemin), "{}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitReserverLaLectureALaPermissionPharmacie() throws Exception {
        // Arrange
        String sansPermission = Jetons.porteur(locataire, "referentiel.lire");

        // Act
        ResultActions reponse = lire(sansPermission, ANTIMICROBIENS);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitBornerLaTailleDePage() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, ANTIMICROBIENS + "?taille=101");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("taille"));
    }

    private String cree() throws Exception {
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS), PIP_TAZO).andExpect(status().isCreated());
        return JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions envoyer(String jeton, MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }
}
