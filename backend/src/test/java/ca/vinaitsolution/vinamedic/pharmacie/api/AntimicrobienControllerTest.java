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
 * VM-01 de bout en bout sur PostgreSQL réel : critères CA-1 à CA-6 de la fiche (docs/stories/VM-01.md), dont le verrou optimiste
 * commun (CA-5, ADR 0040) : ETag à la lecture, If-Match exigé à la modification, 409 nommant l'auteur de la version courante.
 */
class AntimicrobienControllerTest extends IntegrationPostgres {

    private static final String ANTIMICROBIENS = "/api/v1/pharmacie/antimicrobiens";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final LocalDate AUJOURDHUI = LocalDate.now(ZoneId.of("America/Toronto"));
    private static final String PIP_TAZO = "{\"code\": \"PIP-TAZO\", \"libelles\": {\"fr-CA\": \"Pipéracilline-tazobactam\", "
            + "\"en-CA\": \"Piperacillin-tazobactam\"}, \"abreviation\": \"PIP-TAZO\", \"codeAtc\": \"J01CR05\"}";
    private static final String DESCRIPTION = "{\"libelles\": {\"fr-CA\": \"Pipé-tazo\"}, \"abreviation\": \"P/T\", "
            + "\"codeAtc\": \"J01CR05\"}";
    private static final String VERSION_INITIALE = "\"0\"";
    private static final String[] PERMISSIONS_COLLEGUE = {"pharmacie.lire", "pharmacie.administrer", "identite.lire"};

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "pharmacie.lire", "pharmacie.administrer",
            "referentiel.lire", "referentiel.administrer", "audit.configuration.lire");
    private final String lecteur = Jetons.porteur(locataire, "pharmacie.lire");
    private final String voisin = Jetons.porteur(UUID.randomUUID(), "pharmacie.lire", "pharmacie.administrer");
    private final String collegue = Jetons.porteur(locataire, PERMISSIONS_COLLEGUE);

    private static String date(LocalDate jour) {
        return "{\"effetDu\": \"" + jour + "\"}";
    }

    private static String ddd(String voie, String quantite, LocalDate effetDu) {
        return "{\"voie\": \"" + voie + "\", \"quantite\": " + quantite + ", \"unite\": \"G\", \"effetDu\": \"" + effetDu + "\"}";
    }

    @Test
    void doitCreerPuisListerUnAntimicrobienAvecSaClasseAtc() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = lire(lecteur, ANTIMICROBIENS);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].id").value(id))
                .andExpect(jsonPath("$.elements[0].libelles['en-CA']").value("Piperacillin-tazobactam"))
                .andExpect(jsonPath("$.elements[0].classeAtc").value("J01CR"))
                .andExpect(jsonPath("$.elements[0].estSousSurveillance").value(false))
                .andExpect(jsonPath("$.elements[0].dddEnVigueur", hasSize(0)))
                .andExpect(jsonPath("$.elements[0].version").value(0));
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
    void doitModifierLaDescriptionSurLaVersionLueEtRendreLaNouvelleEtiquette() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = modifier(administrateur, id, VERSION_INITIALE);

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        lire(lecteur, ANTIMICROBIENS).andExpect(jsonPath("$.elements[0].abreviation").value("P/T"))
                .andExpect(jsonPath("$.elements[0].libelles['en-CA']").doesNotExist());
    }

    @Test
    void doitLireUnAntimicrobienAvecSonEtiquette() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = lire(lecteur, ANTIMICROBIENS + "/" + id);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, VERSION_INITIALE))
                .andExpect(jsonPath("$.code").value("PIP-TAZO")).andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void doitRefuserLaModificationPrepareeAvantUnAjoutDUnCollegueEnLeNommant() throws Exception {
        // Arrange
        String id = cree();
        lire(collegue, ANTIMICROBIENS);
        nommer(PERMISSIONS_COLLEGUE, "Pharm. Bruno Gagnon");
        envoyer(collegue, post(ANTIMICROBIENS + "/" + id + "/surveillance"), date(AUJOURDHUI)).andExpect(status().isNoContent());

        // Act
        ResultActions reponse = modifier(administrateur, id, VERSION_INITIALE);

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"))
                .andExpect(jsonPath("$.auteur").value("Pharm. Bruno Gagnon"))
                .andExpect(jsonPath("$.modifieLe").isString())
                .andExpect(jsonPath("$.abreviation").doesNotExist());
        lire(lecteur, ANTIMICROBIENS + "/" + id).andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.abreviation").value("PIP-TAZO"));
    }

    @Test
    void doitAccepterLaSaisieSurLaVersionRelueApresLeConflit() throws Exception {
        // Arrange
        String id = cree();
        modifier(collegue, id, VERSION_INITIALE).andExpect(status().isNoContent());
        modifier(administrateur, id, VERSION_INITIALE).andExpect(status().isConflict());
        String relue = lire(administrateur, ANTIMICROBIENS + "/" + id).andReturn().getResponse().getHeader(HttpHeaders.ETAG);

        // Act
        ResultActions reponse = modifier(administrateur, id, relue);

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""));
    }

    @Test
    void doitExigerLaVersionLueParUn428() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = envoyer(administrateur, put(ANTIMICROBIENS + "/" + id), DESCRIPTION);

        // Assert
        reponse.andExpect(status().isPreconditionRequired()).andExpect(jsonPath("$.code").value("commun.conflit.version-requise"));
    }

    @Test
    void doitRefuserUneEtiquetteIllisible() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = modifier(administrateur, id, "W/\"0\"");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("If-Match"))
                .andExpect(jsonPath("$.erreurs[0].code").value("commun.validation.format-invalide"));
    }

    @Test
    void doitTenirPourIntrouvableALaLectureLAntimicrobienDUnAutreTenant() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = lire(voisin, ANTIMICROBIENS + "/" + id);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("pharmacie.antimicrobien.introuvable"));
    }

    @Test
    void doitJournaliserLaCreationEtLaModification() throws Exception {
        // Arrange
        String id = cree();
        modifier(administrateur, id, VERSION_INITIALE);

        // Act
        ResultActions journal = lire(administrateur, "/api/v1/audit/configuration");

        // Assert
        journal.andExpect(jsonPath("$.elements[0].domaine").value("pharmacie.antimicrobien.modifier"))
                .andExpect(jsonPath("$.elements[0].objet").value(id))
                .andExpect(jsonPath("$.elements[1].domaine").value("pharmacie.antimicrobien.creer"));
    }

    @Test
    void doitGarderLaDddEnVigueurQuandUneRevisionFutureEstDefinie() throws Exception {
        // Arrange
        String id = creeAvecCataloguesDesignes();
        envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/ddd"), ddd("IV", "14", AUJOURDHUI));

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/ddd"),
                ddd("IV", "12.5", AUJOURDHUI.plusYears(1)));

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(lecteur, ANTIMICROBIENS).andExpect(jsonPath("$.elements[0].historiqueDdd", hasSize(2)))
                .andExpect(jsonPath("$.elements[0].dddEnVigueur", hasSize(1)))
                .andExpect(jsonPath("$.elements[0].dddEnVigueur[0].quantite").value(14))
                .andExpect(jsonPath("$.elements[0].dddEnVigueur[0].effetDu").value(AUJOURDHUI.toString()));
    }

    @Test
    void doitRefuserUneSecondeDddDeLaMemeVoieALaMemeDate() throws Exception {
        // Arrange
        String id = creeAvecCataloguesDesignes();
        envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/ddd"), ddd("IV", "14", AUJOURDHUI));

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/ddd"), ddd("IV", "16", AUJOURDHUI));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("pharmacie.ddd.deja-definie"));
    }

    @Test
    void doitNommerLaRegleDesParametresIncompletsSansCataloguesDesignes() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/ddd"), ddd("IV", "14", AUJOURDHUI));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("voie"))
                .andExpect(jsonPath("$.erreurs[0].code").value("pharmacie.parametres.incomplets"));
    }

    @Test
    void doitPlacerSousSurveillanceAujourdhui() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance"), date(AUJOURDHUI));

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(lecteur, ANTIMICROBIENS).andExpect(jsonPath("$.elements[0].estSousSurveillance").value(true));
    }

    @Test
    void doitRetirerDeLaSurveillanceEnGardantLaPeriode() throws Exception {
        // Arrange
        String id = cree();
        envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance"), date(AUJOURDHUI));

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance/retrait"),
                date(AUJOURDHUI.plusDays(1)));

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(lecteur, ANTIMICROBIENS).andExpect(jsonPath("$.elements[0].surveillances[0].debut").value(AUJOURDHUI.toString()))
                .andExpect(jsonPath("$.elements[0].surveillances[0].fin").value(AUJOURDHUI.plusDays(1).toString()));
    }

    @Test
    void doitRefuserUneSurveillanceQuiChevaucheraitLaPeriodeClose() throws Exception {
        // Arrange
        String id = cree();
        envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance"), date(AUJOURDHUI));
        envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance/retrait"), date(AUJOURDHUI.plusDays(5)));

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance"),
                date(AUJOURDHUI.plusDays(2)));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("effetDu"))
                .andExpect(jsonPath("$.erreurs[0].code").value("pharmacie.surveillance.chevauchement"));
    }

    @Test
    void doitRefuserUnRetraitLeJourMemeDeLaMiseSousSurveillance() throws Exception {
        // Arrange
        String id = cree();
        envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance"), date(AUJOURDHUI));

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance/retrait"),
                date(AUJOURDHUI));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("effetDu"))
                .andExpect(jsonPath("$.erreurs[0].code").value("pharmacie.surveillance.fin-avant-debut"));
    }

    @Test
    void doitRefuserUnRetraitSansSurveillanceEnCours() throws Exception {
        // Arrange
        String id = cree();

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/surveillance/retrait"),
                date(AUJOURDHUI.plusDays(1)));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("pharmacie.surveillance.absente"));
    }

    @ParameterizedTest(name = "{0} dans le passé → 400 sur effetDu")
    @CsvSource({"surveillance", "ddd"})
    void doitRefuserUneDateDEffetPassee(String suite) throws Exception {
        // Arrange
        String id = creeAvecCataloguesDesignes();
        LocalDate hier = AUJOURDHUI.minusDays(1);
        String corps = "ddd".equals(suite) ? ddd("IV", "14", hier) : date(hier);

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/" + suite), corps);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("effetDu"))
                .andExpect(jsonPath("$.erreurs[0].code").value("pharmacie.date-effet.passee"));
    }

    @ParameterizedTest(name = "{0} → 400 sur « {1} »")
    @CsvSource(delimiter = '|', value = {
            "{\"code\": \"pip\", \"libelles\": {\"fr-CA\": \"P\"}, \"abreviation\": \"P\", \"codeAtc\": \"J01CR05\"}|code|pharmacie.antimicrobien.code-invalide",
            "{\"code\": \"PIP\", \"libelles\": {\"en-CA\": \"P\"}, \"abreviation\": \"P\", \"codeAtc\": \"J01CR05\"}|libelles|pharmacie.libelles.francais-requis",
            "{\"code\": \"PIP\", \"libelles\": {\"fr-CA\": \"P\", \"de-DE\": \"P\"}, \"abreviation\": \"P\", \"codeAtc\": \"J01CR05\"}|libelles|pharmacie.libelles.langue-non-prise-en-charge",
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
            "{\"voie\": \"IV\", \"quantite\": 0, \"unite\": \"G\", \"effetDu\": \"2099-01-01\"}|quantite|pharmacie.ddd.quantite-invalide",
            "{\"voie\": \"IV\", \"quantite\": 14, \"unite\": \"G\"}|effetDu|commun.validation.requis",
            "{\"voie\": \"SC\", \"quantite\": 14, \"unite\": \"G\", \"effetDu\": \"2099-01-01\"}|voie|pharmacie.ddd.voie-inconnue",
            "{\"voie\": \"IV\", \"quantite\": 14, \"unite\": \"MU\", \"effetDu\": \"2099-01-01\"}|unite|pharmacie.ddd.unite-inconnue"})
    void doitNommerLeChampRefuseDUneDdd(String corps, String champ, String code) throws Exception {
        // Arrange
        String id = creeAvecCataloguesDesignes();

        // Act
        ResultActions reponse = envoyer(administrateur, post(ANTIMICROBIENS + "/" + id + "/ddd"), corps);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value(champ))
                .andExpect(jsonPath("$.erreurs[0].code").value(code));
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
        ResultActions reponse = modifier(voisin, id, VERSION_INITIALE);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("pharmacie.antimicrobien.introuvable"));
    }

    @Test
    void doitNeRienMontrerDUnAutreTenant() throws Exception {
        // Arrange
        cree();

        // Act
        ResultActions reponse = lire(voisin, ANTIMICROBIENS);

        // Assert
        reponse.andExpect(jsonPath("$.total").value(0));
    }

    @ParameterizedTest(name = "{0} {1} sans pharmacie.administrer → 403")
    @CsvSource({"POST,", "PUT,/00000000-0000-4000-8000-000000000001", "POST,/00000000-0000-4000-8000-000000000001/ddd",
            "POST,/00000000-0000-4000-8000-000000000001/surveillance",
            "POST,/00000000-0000-4000-8000-000000000001/surveillance/retrait"})
    void doitReserverLesEcrituresAuxAdministrateurs(String methode, String suite) throws Exception {
        // Arrange
        String chemin = ANTIMICROBIENS + (suite == null ? "" : suite);

        // Act
        ResultActions reponse = envoyer(lecteur, "PUT".equals(methode) ? put(chemin) : post(chemin), "{}");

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
        return idCree(envoyer(administrateur, post(ANTIMICROBIENS), PIP_TAZO));
    }

    /** Catalogues de voies (IV, PO) et d'unités (G) créés au référentiel puis désignés dans les paramètres de la pharmacie. */
    private String creeAvecCataloguesDesignes() throws Exception {
        String voies = catalogue("voies", "IV", "PO");
        String unites = catalogue("unites", "G");
        envoyer(administrateur, put("/api/v1/pharmacie/parametres").header(HttpHeaders.IF_MATCH, VERSION_INITIALE),
                "{\"catalogueVoiesId\": \"" + voies + "\", \"catalogueUnitesId\": \"" + unites + "\"}");
        return cree();
    }

    private String catalogue(String code, String... valeurs) throws Exception {
        String id = idCree(envoyer(administrateur, post(CATALOGUES),
                "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}}"));
        for (String valeur : valeurs) {
            envoyer(administrateur, post(CATALOGUES + "/" + id + "/valeurs"),
                    "{\"code\": \"" + valeur + "\", \"libelles\": {\"fr-CA\": \"" + valeur.toLowerCase() + "\"}}");
        }
        return id;
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions envoyer(String jeton, MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions modifier(String jeton, String id, String siCorrespond) throws Exception {
        return envoyer(jeton, put(ANTIMICROBIENS + "/" + id).header(HttpHeaders.IF_MATCH, siCorrespond), DESCRIPTION);
    }

    private void nommer(String[] permissions, String nom) {
        proprietaire().sql("UPDATE identite.utilisateur SET nom_affiche = :nom WHERE locataire_id = :locataire AND sujet = :sujet")
                .param("nom", nom).param("locataire", locataire).param("sujet", Jetons.sujet(permissions)).update();
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }
}
