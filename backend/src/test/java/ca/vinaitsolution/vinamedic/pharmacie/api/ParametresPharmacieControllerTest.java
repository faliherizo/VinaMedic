package ca.vinaitsolution.vinamedic.pharmacie.api;

import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Paramètres de la pharmacie (VM-01, ADR 0041) : désignation des catalogues de voies et d'unités, choix proposés, sous le verrou
 * optimiste commun (ADR 0040) : ETag à la lecture, If-Match exigé au remplacement, 409 nommant l'auteur.
 */
class ParametresPharmacieControllerTest extends IntegrationPostgres {

    private static final String PARAMETRES = "/api/v1/pharmacie/parametres";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String VERSION_INITIALE = "\"0\"";
    private static final String[] PERMISSIONS_COLLEGUE = {"pharmacie.lire", "pharmacie.administrer", "identite.lire"};

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "pharmacie.lire", "pharmacie.administrer",
            "referentiel.lire", "referentiel.administrer");
    private final String collegue = Jetons.porteur(locataire, PERMISSIONS_COLLEGUE);
    private final String lecteur = Jetons.porteur(locataire, "pharmacie.lire");

    @Test
    void doitIndiquerQuAucunCatalogueNEstDesigneALaVersionInitiale() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, VERSION_INITIALE))
                .andExpect(jsonPath("$.catalogueVoiesId").doesNotExist())
                .andExpect(jsonPath("$.voies", hasSize(0))).andExpect(jsonPath("$.unites", hasSize(0)))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void doitProposerLesValeursDuCatalogueDesigne() throws Exception {
        // Arrange
        String voies = catalogue("voies");
        creer(CATALOGUES + "/" + voies + "/valeurs", "{\"code\": \"IV\", \"libelles\": {\"fr-CA\": \"Intraveineuse\"}}");

        // Act
        ResultActions designation = designer(administrateur, VERSION_INITIALE, "{\"catalogueVoiesId\": \"" + voies + "\"}");

        // Assert
        designation.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        lire(lecteur).andExpect(jsonPath("$.catalogueVoiesId").value(voies)).andExpect(jsonPath("$.voies[0].code").value("IV"))
                .andExpect(jsonPath("$.voies[0].libelles['fr-CA']").value("Intraveineuse"))
                .andExpect(jsonPath("$.catalogues[0].code").value("voies"))
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
    }

    @Test
    void doitRefuserUneDesignationSurUneVersionDepasseeEnNommantLAuteur() throws Exception {
        // Arrange
        lire(collegue);
        proprietaire().sql("UPDATE identite.utilisateur SET nom_affiche = :nom WHERE locataire_id = :locataire AND sujet = :sujet")
                .param("nom", "Pharm. Bruno Gagnon").param("locataire", locataire).param("sujet", Jetons.sujet(PERMISSIONS_COLLEGUE))
                .update();
        designer(collegue, VERSION_INITIALE, "{}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = designer(administrateur, VERSION_INITIALE, "{}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"))
                .andExpect(jsonPath("$.auteur").value("Pharm. Bruno Gagnon"));
    }

    @Test
    void doitExigerLaVersionLueParUn428() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(put(PARAMETRES).header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{}"));

        // Assert
        reponse.andExpect(status().isPreconditionRequired()).andExpect(jsonPath("$.code").value("commun.conflit.version-requise"));
    }

    @Test
    void doitNommerLeChampDUnCatalogueInconnu() throws Exception {
        // Act
        ResultActions reponse = designer(administrateur, VERSION_INITIALE, "{\"catalogueUnitesId\": \"" + UUID.randomUUID() + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("catalogueUnitesId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("pharmacie.parametres.catalogue-inconnu"));
    }

    @Test
    void doitReserverLaDesignationAuxAdministrateurs() throws Exception {
        // Act
        ResultActions reponse = designer(lecteur, VERSION_INITIALE, "{}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private String catalogue(String code) throws Exception {
        return JsonPath.read(creer(CATALOGUES, "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}}")
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions creer(String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON)
                .content(corps));
    }

    private ResultActions designer(String jeton, String siCorrespond, String corps) throws Exception {
        return mvc.perform(put(PARAMETRES).header(HttpHeaders.AUTHORIZATION, jeton).header(HttpHeaders.IF_MATCH, siCorrespond)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions lire(String jeton) throws Exception {
        return mvc.perform(get(PARAMETRES).header(HttpHeaders.AUTHORIZATION, jeton));
    }
}
