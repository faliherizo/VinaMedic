package ca.vinaitsolution.vinamedic.pharmacie.api;

import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-01-R de bout en bout sur PostgreSQL réel (déclencheur de l'historique compris) : annulation d'une DDD future, correction
 * d'une DDD en vigueur, annulation d'un retrait programmé, journal des reprises ; If-Match exigé, permission distincte, tenant étanche.
 */
class RepriseControllerTest extends IntegrationPostgres {

    private static final String ANTIMICROBIENS = "/api/v1/pharmacie/antimicrobiens";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final LocalDate AUJOURDHUI = LocalDate.now(ZoneId.of("America/Toronto"));
    private static final String MOTIF = "Saisie erronée signalée par la pharmacienne";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "pharmacie.lire", "pharmacie.administrer",
            "pharmacie.reprendre", "referentiel.lire", "referentiel.administrer");
    private final String sansReprise = Jetons.porteur(locataire, "pharmacie.lire", "pharmacie.administrer");
    private String id;

    @BeforeEach
    void creerAvecCataloguesDesignes() throws Exception {
        String voies = catalogue("voies", "IV");
        String unites = catalogue("unites", "G", "MG");
        envoyer(administrateur, put("/api/v1/pharmacie/parametres").header(HttpHeaders.IF_MATCH, "\"0\""),
                "{\"catalogueVoiesId\": \"" + voies + "\", \"catalogueUnitesId\": \"" + unites + "\"}")
                .andExpect(status().isNoContent());
        id = JsonPath.read(envoyer(administrateur, post(ANTIMICROBIENS), "{\"code\": \"PIP-TAZO\", \"libelles\": {\"fr-CA\": "
                + "\"Pipéracilline-tazobactam\"}, \"abreviation\": \"P/T\", \"codeAtc\": \"J01CR05\"}").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String catalogue(String code, String... valeurs) throws Exception {
        String catalogue = JsonPath.read(envoyer(administrateur, post(CATALOGUES), "{\"code\": \"" + code + "\", \"libelles\": "
                + "{\"fr-CA\": \"" + code + "\"}}").andReturn().getResponse().getContentAsString(), "$.id");
        for (String valeur : valeurs) {
            envoyer(administrateur, post(CATALOGUES + "/" + catalogue + "/valeurs"), "{\"code\": \"" + valeur + "\", \"libelles\": "
                    + "{\"fr-CA\": \"" + valeur + "\"}}").andExpect(status().isCreated());
        }
        return catalogue;
    }

    private ResultActions envoyer(String jeton, MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private void ddd(String quantite, LocalDate effetDu) throws Exception {
        envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/ddd"), "{\"voie\": \"IV\", \"quantite\": " + quantite
                + ", \"unite\": \"G\", \"effetDu\": \"" + effetDu + "\"}").andExpect(status().isNoContent());
    }

    private ResultActions reprendre(String jeton, String suite, String version, String corps) throws Exception {
        MockHttpServletRequestBuilder requete = post(ANTIMICROBIENS + "/" + id + suite);
        return envoyer(jeton, version == null ? requete : requete.header(HttpHeaders.IF_MATCH, version), corps);
    }

    private static String annulation(LocalDate effetDu, String motif) {
        return "{\"voie\": \"IV\", \"effetDu\": \"" + effetDu + "\", \"motif\": \"" + motif + "\"}";
    }

    private ResultActions lire(String jeton, String suite) throws Exception {
        return mvc.perform(get(ANTIMICROBIENS + "/" + id + suite).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    @Test
    void doitAnnulerUneDddFutureEtLaRetirerDeLHistorique() throws Exception {
        // Arrange
        ddd("14", AUJOURDHUI.plusDays(30));

        // Act
        ResultActions reponse = reprendre(administrateur, "/ddd/annulation", "\"1\"", annulation(AUJOURDHUI.plusDays(30), MOTIF));

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""));
        lire(administrateur, "").andExpect(jsonPath("$.historiqueDdd", hasSize(0)));
    }

    @Test
    void doitPermettreDeRedefinirLaMemeEcheanceApresAnnulation() throws Exception {
        // Arrange
        ddd("14", AUJOURDHUI.plusDays(30));
        reprendre(administrateur, "/ddd/annulation", "\"1\"", annulation(AUJOURDHUI.plusDays(30), MOTIF))
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/ddd"), "{\"voie\": \"IV\", "
                + "\"quantite\": 1.4, \"unite\": \"G\", \"effetDu\": \"" + AUJOURDHUI.plusDays(30) + "\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(administrateur, "").andExpect(jsonPath("$.historiqueDdd[0].quantite").value(1.4));
    }

    @Test
    void doitRefuserDAnnulerUneDddDejaEnVigueur() throws Exception {
        // Arrange
        ddd("14", AUJOURDHUI);

        // Act
        ResultActions reponse = reprendre(administrateur, "/ddd/annulation", "\"1\"", annulation(AUJOURDHUI, MOTIF));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("pharmacie.reprise.deja-en-vigueur"));
    }

    @Test
    void doitCorrigerUneDddEnVigueurEtGarderLAvantAuJournal() throws Exception {
        // Arrange
        ddd("14", AUJOURDHUI);

        // Act
        ResultActions reponse = reprendre(administrateur, "/ddd/correction", "\"1\"", "{\"voie\": \"IV\", \"effetDu\": \""
                + AUJOURDHUI + "\", \"quantite\": 1.4, \"unite\": \"G\", \"motif\": \"" + MOTIF + "\"}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""));
        lire(administrateur, "").andExpect(jsonPath("$.dddEnVigueur[0].quantite").value(1.4));
        lire(administrateur, "/reprises").andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].nature").value("CORRECTION_DDD"))
                .andExpect(jsonPath("$.elements[0].avant.quantite").value(14))
                .andExpect(jsonPath("$.elements[0].apres.quantite").value(1.4))
                .andExpect(jsonPath("$.elements[0].motif").value(MOTIF))
                .andExpect(jsonPath("$.elements[0].le").isString());
    }

    @Test
    void doitRefuserDeCorrigerUneDddFuture() throws Exception {
        // Arrange
        ddd("14", AUJOURDHUI.plusDays(30));

        // Act
        ResultActions reponse = reprendre(administrateur, "/ddd/correction", "\"1\"", "{\"voie\": \"IV\", \"effetDu\": \""
                + AUJOURDHUI.plusDays(30) + "\", \"quantite\": 1.4, \"unite\": \"G\", \"motif\": \"" + MOTIF + "\"}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("pharmacie.reprise.pas-encore-en-vigueur"));
    }

    @Test
    void doitAnnulerLeRetraitProgrammeEtRouvrirLaPeriode() throws Exception {
        // Arrange
        envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance"), "{\"effetDu\": \"" + AUJOURDHUI + "\"}")
                .andExpect(status().isNoContent());
        envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance/retrait"), "{\"effetDu\": \""
                + AUJOURDHUI.plusDays(10) + "\"}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = reprendre(administrateur, "/surveillance/retrait/annulation", "\"2\"", "{\"motif\": \"" + MOTIF
                + "\"}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"3\""));
        lire(administrateur, "").andExpect(jsonPath("$.surveillances[0].fin").doesNotExist());
        lire(administrateur, "/reprises").andExpect(jsonPath("$.elements[0].nature").value("ANNULATION_RETRAIT"))
                .andExpect(jsonPath("$.elements[0].finAvant").value(AUJOURDHUI.plusDays(10).toString()));
    }

    @Test
    void doitRefuserDAnnulerUnRetraitQuiNEstPasProgramme() throws Exception {
        // Act
        ResultActions reponse = reprendre(administrateur, "/surveillance/retrait/annulation", "\"0\"", "{\"motif\": \"" + MOTIF
                + "\"}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("pharmacie.reprise.aucun-retrait-programme"));
    }

    @Test
    void doitNommerLeMotifInvalide() throws Exception {
        // Arrange
        ddd("14", AUJOURDHUI.plusDays(30));

        // Act
        ResultActions reponse = reprendre(administrateur, "/ddd/annulation", "\"1\"", annulation(AUJOURDHUI.plusDays(30), "court"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("motif"))
                .andExpect(jsonPath("$.erreurs[0].code").value("pharmacie.reprise.motif-invalide"));
    }

    @Test
    void doitTenirPourIntrouvableUneDddAbsente() throws Exception {
        // Act
        ResultActions reponse = reprendre(administrateur, "/ddd/annulation", "\"0\"", annulation(AUJOURDHUI.plusDays(30), MOTIF));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("pharmacie.ddd.introuvable"));
    }

    @Test
    void doitExigerLaVersionLue() throws Exception {
        // Arrange
        ddd("14", AUJOURDHUI.plusDays(30));

        // Act
        ResultActions reponse = reprendre(administrateur, "/ddd/annulation", null, annulation(AUJOURDHUI.plusDays(30), MOTIF));

        // Assert
        reponse.andExpect(status().isPreconditionRequired()).andExpect(jsonPath("$.code").value("commun.conflit.version-requise"));
    }

    @Test
    void doitRefuserUneRepriseSurUneVersionDepassee() throws Exception {
        // Arrange
        ddd("14", AUJOURDHUI.plusDays(30));

        // Act
        ResultActions reponse = reprendre(administrateur, "/ddd/annulation", "\"0\"", annulation(AUJOURDHUI.plusDays(30), MOTIF));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"));
    }

    @ParameterizedTest(name = "POST …{0} sans pharmacie.reprendre → 403")
    @ValueSource(strings = {"/ddd/annulation", "/ddd/correction", "/surveillance/retrait/annulation"})
    void doitReserverLaRepriseASaPermission(String suite) throws Exception {
        // Act
        ResultActions reponse = reprendre(sansReprise, suite, "\"0\"", "{}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitTenirPourIntrouvableLeJournalDUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = lire(Jetons.porteur(UUID.randomUUID(), "pharmacie.lire"), "/reprises");

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("pharmacie.antimicrobien.introuvable"));
    }

    @Test
    void doitReserverLeJournalALaLectureDeLaPharmacie() throws Exception {
        // Act
        ResultActions reponse = lire(Jetons.porteur(locataire, "referentiel.lire"), "/reprises");

        // Assert
        reponse.andExpect(status().isForbidden());
    }
}
