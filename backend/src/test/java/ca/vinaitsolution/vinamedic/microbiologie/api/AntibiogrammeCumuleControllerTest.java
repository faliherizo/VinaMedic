package ca.vinaitsolution.vinamedic.microbiologie.api;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.ECOLI;
import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.SAUR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-14 de bout en bout sur PostgreSQL réel : jeu de référence (§ 6) calculé par l'API, égalité au centième ; seuil du tenant,
 * filtres nommés en 400, permissions distinctes (403), export CSV et XLSX, paramètres sous verrou optimiste (409, 428).
 */
class AntibiogrammeCumuleControllerTest extends IntegrationPostgres {

    private static final String CUMULS = "/api/v1/microbiologie/antibiogrammes-cumules";
    private static final String PARAMETRES = "/api/v1/microbiologie/parametres-cumul";
    private static final String SEMESTRE = "?du=2026-01-01&au=2026-06-30";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "pharmacie.lire", "pharmacie.administrer",
            "organisation.lire", "organisation.administrer", "referentiel.lire", "referentiel.administrer", "microbiologie.cumul.lire", "microbiologie.cumul.exporter",
            "microbiologie.cumul.parametrer");
    private final String lecteur = Jetons.porteur(locataire, "microbiologie.cumul.lire");

    @Autowired
    private AntibiogrammeRepository antibiogrammes;

    @BeforeEach
    void configurerLeTenant() throws Exception {
        activerLaMicrobiologie(locataire);
        JeuCumulReference.enregistrer(new LocataireId(locataire), new LocataireId(UUID.randomUUID()), antibiogrammes::ajouter,
                antibiogrammes::ajouterVersion);
        for (List<String> antimicrobien : List.of(List.of("CEFTRI", "J01DD04", "CRO"), List.of("MERO", "J01DH02", "MEM"),
                List.of("VANCO", "J01XA01", "VAN"))) {
            envoyer(administrateur, "/api/v1/pharmacie/antimicrobiens", "{\"code\": \"" + antimicrobien.getFirst()
                    + "\", \"libelles\": {\"fr-CA\": \"" + antimicrobien.getFirst() + "\"}, \"abreviation\": \""
                    + antimicrobien.getLast() + "\", \"codeAtc\": \"" + antimicrobien.get(1) + "\"}")
                    .andExpect(status().isCreated());
        }
    }

    @Test
    void doitCalculerLeJeuDeReferenceAuCentiemeAvecLeSeuilDuTenant() throws Exception {
        // Arrange
        definir(administrateur, "\"0\"", "{\"seuilMinimal\": 3}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = lire(lecteur, CUMULS + SEMESTRE);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.du").value("2026-01-01"))
                .andExpect(jsonPath("$.seuilMinimal").value(3)).andExpect(jsonPath("$.versionParametres").value(1))
                .andExpect(jsonPath("$.premiersIsolats").value(6))
                .andExpect(jsonPath("$.organismes[0].id").value(ECOLI.toString()))
                .andExpect(jsonPath("$.organismes[0].isolats").value(5))
                .andExpect(jsonPath("$.organismes[1].id").value(SAUR.toString()))
                .andExpect(jsonPath("$.antimicrobiens[*].code").value(contains("CEFTRI", "MERO", "VANCO")))
                .andExpect(jsonPath("$.antimicrobiens[0].abreviation").value("CRO"))
                .andExpect(jsonPath("$.antimicrobiens[0].classeAtc").value("J01DD"))
                .andExpect(jsonPath("$.cases", hasSize(3)))
                .andExpect(jsonPath("$.cases[?(@.antimicrobien == 'CEFTRI')].pourcentageSensible").value(60.0))
                .andExpect(jsonPath("$.cases[?(@.antimicrobien == 'CEFTRI')].testes").value(5))
                .andExpect(jsonPath("$.cases[?(@.antimicrobien == 'CEFTRI')].intermediaires").value(1))
                .andExpect(jsonPath("$.cases[?(@.antimicrobien == 'MERO')].pourcentageSensible").value(100.0))
                .andExpect(jsonPath("$.cases[?(@.antimicrobien == 'VANCO')].sousSeuil").value(true));
    }

    @Test
    void doitFiltrerParClasseAtcEtTypeDeSpecimenDansLUrl() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, CUMULS + SEMESTRE + "&classeAtc=J01DD&typeSpecimen=" + JeuCumulReference.URINE);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.premiersIsolats").value(4))
                .andExpect(jsonPath("$.cases", hasSize(1))).andExpect(jsonPath("$.cases[0].antimicrobien").value("CEFTRI"))
                .andExpect(jsonPath("$.cases[0].resistants").value(1)).andExpect(jsonPath("$.cases[0].sousSeuil").value(true));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "?au=2026-06-30|du|commun.validation.requis",
            "?du=2026-13-01&au=2026-06-30|du|commun.validation.format-invalide",
            "?du=2026-06-30&au=2026-01-01|au|microbiologie.cumul.periode-invalide",
            "?du=2020-01-01&au=2026-01-01|au|microbiologie.cumul.periode-trop-longue",
            "?du=2026-01-01&au=2026-06-30&organisme=pas-un-uuid|organisme|commun.validation.format-invalide",
            "?du=2026-01-01&au=2026-06-30&unite=x|unite|commun.validation.format-invalide",
            "?du=2026-01-01&au=2026-06-30&classeAtc=j01|classeAtc|microbiologie.cumul.classe-atc-invalide"})
    void doitRefuserUnFiltreInvalideEnLeNommant(String requete, String champ, String code) throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, CUMULS + requete);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value(champ))
                .andExpect(jsonPath("$.erreurs[0].code").value(code));
    }

    @Test
    void doitExporterUnCsvTraduitSousUnNomTireDeLaPeriode() throws Exception {
        // Act
        ResultActions reponse = lire(administrateur, CUMULS + "/export" + SEMESTRE + "&format=csv");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.CONTENT_TYPE, containsString("text/csv")))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        containsString("antibiogramme-cumule-2026-01-01-2026-06-30.csv")));
        assertThat(reponse.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains("Période;2026-01-01 → 2026-06-30").contains("Version des paramètres;0")
                .contains("Organisme;Antimicrobien").contains("CRO;J01DD;5;5;3;1;1;Moins de 30 isolats");
    }

    @Test
    void doitExporterUnClasseurXlsxFiltrable() throws Exception {
        // Act
        byte[] contenu = lire(administrateur, CUMULS + "/export" + SEMESTRE + "&format=xlsx").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        // Assert
        assertThat(new XSSFWorkbook(new ByteArrayInputStream(contenu)).getSheetAt(0).getCTWorksheet().getAutoFilter().getRef())
                .isEqualTo("A1:I4");
    }

    @Test
    void doitRefuserUnFormatDExportInconnu() throws Exception {
        // Act
        ResultActions reponse = lire(administrateur, CUMULS + "/export" + SEMESTRE + "&format=pdf");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("format"))
                .andExpect(jsonPath("$.erreurs[0].code").value("microbiologie.cumul.format-invalide"));
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({"GET," + CUMULS + SEMESTRE + ",microbiologie.cumul.exporter", "GET," + CUMULS + "/options,microbiologie.lire",
            "GET," + PARAMETRES + ",microbiologie.lire", "GET," + CUMULS + "/export" + SEMESTRE + ",microbiologie.cumul.lire",
            "PUT," + PARAMETRES + ",microbiologie.cumul.lire"})
    void doitReserverChaqueRouteASaPermission(String methode, String chemin, String permissionInsuffisante) throws Exception {
        // Act
        ResultActions reponse = mvc.perform((methode.equals("PUT") ? put(chemin) : get(chemin))
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, permissionInsuffisante))
                .header(HttpHeaders.IF_MATCH, "\"0\"").contentType(MediaType.APPLICATION_JSON).content("{\"seuilMinimal\": 3}"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitProposerLesInstallationsEtLesAntimicrobiensAuxFiltres() throws Exception {
        // Arrange
        envoyer(administrateur, "/api/v1/installations", "{\"code\": \"HULL\", \"nom\": \"Hôpital de Hull\", "
                + "\"activeDu\": \"2020-01-01\"}").andExpect(status().isCreated());
        String catalogue = JsonPath.read(envoyer(administrateur, "/api/v1/referentiels/catalogues", "{\"code\": \"antibiotique\", "
                + "\"libelles\": {\"fr-CA\": \"Antibiotiques\"}}").andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString(), "$.id");
        envoyer(administrateur, "/api/v1/referentiels/catalogues/" + catalogue + "/valeurs", "{\"code\": \"MERO\", \"libelles\": "
                + "{\"fr-CA\": \"Méropénem\"}, \"ordre\": 1, \"effetDu\": \"2020-01-01\"}").andExpect(status().isCreated());
        envoyer(administrateur, "/api/v1/referentiels/designations", "{\"role\": \"microbiologie.antibiotiques\", \"catalogueId\": \""
                + catalogue + "\"}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = lire(lecteur, CUMULS + "/options");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.installations[0].nom").value("Hôpital de Hull"))
                .andExpect(jsonPath("$.unites", hasSize(0))).andExpect(jsonPath("$.antimicrobiens[0].code").value("MERO"))
                .andExpect(jsonPath("$.antimicrobiens[0].abreviation").value("MEM"))
                .andExpect(jsonPath("$.classesAtc[0]").value("J01DH")).andExpect(jsonPath("$.typesSpecimen", hasSize(0)));
    }

    @Test
    void doitRendreLesParametresDeLaNormeAvecLeurEtiquette() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, PARAMETRES);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.seuilMinimal").value(30)).andExpect(jsonPath("$.specimensDepistage", hasSize(0)));
    }

    @Test
    void doitRefuserUneDefinitionConcurrenteEnNommantLAuteur() throws Exception {
        // Arrange
        definir(administrateur, "\"0\"", "{\"seuilMinimal\": 10}").andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""));

        // Act
        ResultActions reponse = definir(administrateur, "\"0\"", "{\"seuilMinimal\": 5}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"));
    }

    @Test
    void doitExigerLaVersionLuePourDefinirLesParametres() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(put(PARAMETRES).header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"seuilMinimal\": 5}"));

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitNommerLeChampDUnSeuilHorsBornes() throws Exception {
        // Act
        ResultActions reponse = definir(administrateur, "\"0\"", "{\"seuilMinimal\": 0, \"specimensDepistage\": [\""
                + UUID.randomUUID() + "\"]}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ").value(
                containsInAnyOrder("seuilMinimal", "specimensDepistage")));
    }

    private ResultActions definir(String jeton, String version, String corps) throws Exception {
        return mvc.perform(put(PARAMETRES).header(HttpHeaders.AUTHORIZATION, jeton).header(HttpHeaders.IF_MATCH, version)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    /** L'opérateur de la plateforme active la microbiologie du tenant (inactive par défaut, ADR 0043). */
    private void activerLaMicrobiologie(UUID tenant) throws Exception {
        mvc.perform(post("/api/v1/plateforme/locataires/" + tenant + "/modules").header(HttpHeaders.AUTHORIZATION,
                Jetons.porteurPlateforme("plateforme.locataires.lire", "plateforme.locataires.administrer"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"inactifs\": []}")).andExpect(status().isNoContent());
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content(corps));
    }
}
