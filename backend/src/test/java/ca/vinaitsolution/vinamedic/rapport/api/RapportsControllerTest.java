package ca.vinaitsolution.vinamedic.rapport.api;

import ca.vinaitsolution.vinamedic.intervention.infrastructure.DonneesInterventionEssai;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Rapports de bout en bout sur PostgreSQL réel (VM-15, EF-04 à EF-07) : catalogue des types, rapport ad hoc des interventions,
 * rapports préconfigurés (If-Match), exports CSV/XLSX/PDF, permissions distinctes, autre tenant, erreurs nommant le champ.
 */
class RapportsControllerTest extends IntegrationPostgres {

    private static final String RAPPORT = "/api/v1/rapport";
    private static final String MODELES = RAPPORT + "/modeles";
    private static final String AUJOURDHUI = LocalDate.now(ZoneId.of("America/Toronto")).toString();
    private static final String INTERVENTIONS_DU_JOUR = "{\"type\": \"INTERVENTIONS\", \"filtres\": {\"types\": [\"DESESCALADE\"]}, "
            + "\"du\": \"" + AUJOURDHUI + "\", \"au\": \"" + AUJOURDHUI + "\"}";

    private final UUID locataire = UUID.randomUUID();
    private final String pharmacien = Jetons.porteur(locataire, "rapport.executer", "intervention.lire", "intervention.creer");
    private final String superutilisatrice = Jetons.porteur(locataire, "rapport.modeles.administrer");
    private final String sansDroit = Jetons.porteur(locataire, "intervention.lire");
    private final String voisin = Jetons.porteur(UUID.randomUUID(), "rapport.executer", "rapport.modeles.administrer");
    private final DonneesInterventionEssai donnees = new DonneesInterventionEssai(proprietaire(), locataire);

    @BeforeEach
    void consignerDeuxDesescalades() throws Exception {
        donnees.catalogues();
        for (int rang = 0; rang < 2; rang++) {
            UUID patient = UUID.randomUUID();
            donnees.usager(patient);
            envoyer(post("/api/v1/intervention/interventions"), pharmacien, "{\"patientId\": \"" + patient + "\", \"type\": "
                    + "\"DESESCALADE\", \"recommandation\": \"Passer à la ceftriaxone\"}").andExpect(status().isCreated());
        }
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private static String modele(String code, String periode) {
        return "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"Interventions\"}, \"type\": \"INTERVENTIONS\", "
                + "\"filtres\": {}, " + periode + "}";
    }

    private String modeleCree(String code) throws Exception {
        String chemin = envoyer(post(MODELES), superutilisatrice, modele(code, "\"joursGlissants\": 30"))
                .andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.ETAG, "\"0\"")).andReturn().getResponse()
                .getHeader(HttpHeaders.LOCATION);
        return chemin.substring(chemin.lastIndexOf('/') + 1);
    }

    @Test
    void doitListerLesQuatreTypesAvecLeursFiltresEtRegroupements() throws Exception {
        // Act
        ResultActions types = lire(pharmacien, RAPPORT + "/types");

        // Assert
        types.andExpect(status().isOk()).andExpect(jsonPath("$[*].type").value(org.hamcrest.Matchers.contains("CONSOMMATION", "ALERTES",
                        "INTERVENTIONS", "RESISTANCE", "CORRELATION")))
                .andExpect(jsonPath("$[0].filtres", hasSize(4))).andExpect(jsonPath("$[0].regroupements[0]").value("MOLECULE"));
    }

    @Test
    void doitProduireLeRapportAdHocDesInterventionsEnAttente() throws Exception {
        // Act
        ResultActions rapport = envoyer(post(RAPPORT + "/executions"), pharmacien, INTERVENTIONS_DU_JOUR);

        // Assert
        rapport.andExpect(status().isOk()).andExpect(jsonPath("$.type").value("INTERVENTIONS"))
                .andExpect(jsonPath("$.colonnes[*].code").value(org.hamcrest.Matchers.contains("type", "resultat", "nombre")))
                .andExpect(jsonPath("$.colonnes[2].nature").value("NOMBRE"))
                .andExpect(jsonPath("$.lignes", hasSize(1))).andExpect(jsonPath("$.lignes[0][0]").value("Désescalade"))
                .andExpect(jsonPath("$.lignes[0][1]").value("En attente de réponse")).andExpect(jsonPath("$.lignes[0][2]").value("2"));
    }

    @Test
    void doitLibellerLeRapportDansLaLangueDeLaPersonne() throws Exception {
        // Act
        ResultActions rapport = mvc.perform(post(RAPPORT + "/executions").header(HttpHeaders.AUTHORIZATION, pharmacien)
                .header(HttpHeaders.ACCEPT_LANGUAGE, "en-CA").contentType(MediaType.APPLICATION_JSON).content(INTERVENTIONS_DU_JOUR));

        // Assert
        rapport.andExpect(status().isOk()).andExpect(jsonPath("$.lignes[0][0]").value("EN"))
                .andExpect(jsonPath("$.lignes[0][1]").value("Awaiting response"));
    }

    @Test
    void doitProduireLesCorrelationsAvecLeursSynthesesMemeSansDonnees() throws Exception {
        // Act
        ResultActions rapport = envoyer(post(RAPPORT + "/executions"), pharmacien, "{\"type\": \"CORRELATION\", \"regroupement\": "
                + "\"UNITE_MOIS\", \"filtres\": {\"evenements\": [\"" + UUID.randomUUID() + "\"]}, \"du\": \"2026-01-01\", \"au\": \"2026-03-31\"}");

        // Assert
        rapport.andExpect(status().isOk()).andExpect(jsonPath("$.lignes", hasSize(0)))
                .andExpect(jsonPath("$.syntheses[0].code").value("consommation-resistance"))
                .andExpect(jsonPath("$.syntheses[0].points").value(0)).andExpect(jsonPath("$.syntheses[1].valeur").doesNotExist());
    }

    @Test
    void doitNommerChaqueChampInvalideDUnRapportAdHoc() throws Exception {
        // Act
        ResultActions invalide = envoyer(post(RAPPORT + "/executions"), pharmacien, "{\"type\": \"MORTALITE\", \"du\": \"2026-06-30\", "
                + "\"au\": \"2026-01-01\"}");

        // Assert
        invalide.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs", hasSize(2)))
                .andExpect(content().string(containsString("rapport.type.inconnu")))
                .andExpect(content().string(containsString("rapport.periode.invalide")));
    }

    @Test
    void doitRefuserUnFiltreOuUnRegroupementQueLeTypeNAdmetPas() throws Exception {
        // Act
        ResultActions filtre = envoyer(post(RAPPORT + "/executions"), pharmacien, "{\"type\": \"INTERVENTIONS\", \"filtres\": "
                + "{\"regles\": [\"R1\"]}, \"joursGlissants\": 7}");

        // Assert
        filtre.andExpect(status().isBadRequest()).andExpect(content().string(containsString("rapport.filtre.inconnu")));
        envoyer(post(RAPPORT + "/executions"), pharmacien, "{\"type\": \"INTERVENTIONS\", \"regroupement\": \"MOLECULE\", "
                + "\"joursGlissants\": 7}").andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("rapport.regroupement.inconnu")));
    }

    @Test
    void doitCreerModifierListerEtExecuterUnRapportPreconfigure() throws Exception {
        // Arrange
        String modele = modeleCree("INTERVENTIONS-30J");

        // Act
        ResultActions modification = mvc.perform(put(MODELES + "/" + modele).header(HttpHeaders.AUTHORIZATION, superutilisatrice)
                .header(HttpHeaders.IF_MATCH, "\"0\"").contentType(MediaType.APPLICATION_JSON)
                .content(modele("IGNORE", "\"du\": \"" + AUJOURDHUI + "\", \"au\": \"" + AUJOURDHUI + "\"")));

        // Assert
        modification.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        lire(pharmacien, MODELES).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code").value("INTERVENTIONS-30J")).andExpect(jsonPath("$[0].du").value(AUJOURDHUI))
                .andExpect(jsonPath("$[0].joursGlissants").doesNotExist()).andExpect(jsonPath("$[0].version").value(1));
        lire(pharmacien, MODELES + "/" + modele + "/execution").andExpect(status().isOk())
                .andExpect(jsonPath("$.lignes[0][2]").value("2"));
    }

    @Test
    void doitRefuserUneModificationSurUneVersionDepasseeOuSansIfMatch() throws Exception {
        // Arrange
        String modele = modeleCree("INTERVENTIONS-30J");
        String corps = modele("IGNORE", "\"joursGlissants\": 7");
        mvc.perform(put(MODELES + "/" + modele).header(HttpHeaders.AUTHORIZATION, superutilisatrice).header(HttpHeaders.IF_MATCH, "\"0\"")
                .contentType(MediaType.APPLICATION_JSON).content(corps)).andExpect(status().isNoContent());

        // Act
        ResultActions depassee = mvc.perform(put(MODELES + "/" + modele).header(HttpHeaders.AUTHORIZATION, superutilisatrice)
                .header(HttpHeaders.IF_MATCH, "\"0\"").contentType(MediaType.APPLICATION_JSON).content(corps));

        // Assert
        depassee.andExpect(status().isConflict());
        envoyer(put(MODELES + "/" + modele), superutilisatrice, corps).andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserUnCodeDeModeleExistantEtNommerLesChampsInvalides() throws Exception {
        // Arrange
        modeleCree("INTERVENTIONS-30J");

        // Act
        ResultActions existant = envoyer(post(MODELES), superutilisatrice, modele("INTERVENTIONS-30J", "\"joursGlissants\": 30"));

        // Assert
        existant.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("rapport.modele.code-existant"));
        envoyer(post(MODELES), superutilisatrice, "{\"code\": \"bas\", \"libelles\": {}, \"type\": \"INTERVENTIONS\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs", hasSize(3)));
    }

    @Test
    void doitExporterEnCsvXlsxEtPdfEnPieceJointeSansCache() throws Exception {
        // Act
        ResultActions csv = envoyer(post(RAPPORT + "/exports").param("format", "csv"), pharmacien, INTERVENTIONS_DU_JOUR);

        // Assert
        csv.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment; filename=\"rapport-interventions-")))
                .andExpect(content().string(containsString("Désescalade;En attente de réponse;2")));
        envoyer(post(RAPPORT + "/exports").param("format", "xlsx"), pharmacien, INTERVENTIONS_DU_JOUR).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, containsString("spreadsheetml")));
        envoyer(post(RAPPORT + "/exports").param("format", "pdf"), pharmacien, INTERVENTIONS_DU_JOUR).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"));
    }

    @Test
    void doitRefuserUnFormatDExportInconnu() throws Exception {
        // Act
        ResultActions inconnu = envoyer(post(RAPPORT + "/exports").param("format", "docx"), pharmacien, INTERVENTIONS_DU_JOUR);

        // Assert
        inconnu.andExpect(status().isBadRequest()).andExpect(content().string(containsString("rapport.format.inconnu")));
    }

    @Test
    void doitSeparerExecutionEtAdministrationDesRapports() throws Exception {
        // Act
        ResultActions creation = envoyer(post(MODELES), pharmacien, modele("CONSO", "\"joursGlissants\": 30"));

        // Assert
        creation.andExpect(status().isForbidden());
        envoyer(post(RAPPORT + "/executions"), superutilisatrice, INTERVENTIONS_DU_JOUR).andExpect(status().isForbidden());
        envoyer(post(RAPPORT + "/exports").param("format", "csv"), sansDroit, INTERVENTIONS_DU_JOUR).andExpect(status().isForbidden());
        lire(sansDroit, RAPPORT + "/types").andExpect(status().isForbidden());
        lire(superutilisatrice, MODELES).andExpect(status().isOk());
    }

    @Test
    void doitTaireLesRapportsEtDonneesDUnAutreTenant() throws Exception {
        // Arrange
        String modele = modeleCree("INTERVENTIONS-30J");

        // Act
        ResultActions execution = lire(voisin, MODELES + "/" + modele + "/execution");

        // Assert
        execution.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("rapport.modele.introuvable"));
        lire(voisin, MODELES).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        envoyer(post(RAPPORT + "/executions"), voisin, INTERVENTIONS_DU_JOUR).andExpect(status().isOk())
                .andExpect(jsonPath("$.lignes", hasSize(0)));
        mvc.perform(put(MODELES + "/" + modele).header(HttpHeaders.AUTHORIZATION, voisin).header(HttpHeaders.IF_MATCH, "\"0\"")
                .contentType(MediaType.APPLICATION_JSON).content(modele("X", "\"joursGlissants\": 7"))).andExpect(status().isNotFound());
    }
}
