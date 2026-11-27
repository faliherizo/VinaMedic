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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Paramètres de la pharmacie (VM-01, ADR 0041) : désignation des catalogues de voies et d'unités, choix proposés. */
class ParametresPharmacieControllerTest extends IntegrationPostgres {

    private static final String PARAMETRES = "/api/v1/pharmacie/parametres";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "pharmacie.lire", "pharmacie.administrer",
            "referentiel.lire", "referentiel.administrer");
    private final String lecteur = Jetons.porteur(locataire, "pharmacie.lire");

    @Test
    void doitIndiquerQuAucunCatalogueNEstDesigne() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.catalogueVoiesId").doesNotExist())
                .andExpect(jsonPath("$.voies", hasSize(0))).andExpect(jsonPath("$.unites", hasSize(0)));
    }

    @Test
    void doitProposerLesValeursDuCatalogueDesigne() throws Exception {
        // Arrange
        String voies = catalogue("voies");
        envoyer(administrateur, "/" + voies + "/valeurs", "{\"code\": \"IV\", \"libelles\": {\"fr-CA\": \"Intraveineuse\"}}", CATALOGUES);

        // Act
        ResultActions designation = envoyer(administrateur, "", "{\"catalogueVoiesId\": \"" + voies + "\"}", PARAMETRES);

        // Assert
        designation.andExpect(status().isNoContent());
        lire(lecteur).andExpect(jsonPath("$.catalogueVoiesId").value(voies)).andExpect(jsonPath("$.voies[0].code").value("IV"))
                .andExpect(jsonPath("$.voies[0].libelles['fr-CA']").value("Intraveineuse"))
                .andExpect(jsonPath("$.catalogues[0].code").value("voies"));
    }

    @Test
    void doitNommerLeChampDUnCatalogueInconnu() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, "", "{\"catalogueUnitesId\": \"" + UUID.randomUUID() + "\"}", PARAMETRES);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("catalogueUnitesId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("pharmacie.parametres.catalogue-inconnu"));
    }

    @Test
    void doitReserverLaDesignationAuxAdministrateurs() throws Exception {
        // Act
        ResultActions reponse = envoyer(lecteur, "", "{}", PARAMETRES);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private String catalogue(String code) throws Exception {
        return JsonPath.read(envoyer(administrateur, "", "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}}",
                CATALOGUES).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions envoyer(String jeton, String suite, String corps, String base) throws Exception {
        return mvc.perform(post(base + suite).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content(corps));
    }

    private ResultActions lire(String jeton) throws Exception {
        return mvc.perform(get(PARAMETRES).header(HttpHeaders.AUTHORIZATION, jeton));
    }
}
