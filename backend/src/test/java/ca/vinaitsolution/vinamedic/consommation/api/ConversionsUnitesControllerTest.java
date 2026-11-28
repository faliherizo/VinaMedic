package ca.vinaitsolution.vinamedic.consommation.api;

import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Conversions d'unités par l'API (CA-10) : définition, lecture, refus d'une redéfinition, permissions. */
class ConversionsUnitesControllerTest extends IntegrationPostgres {

    private static final String CONVERSIONS = "/api/v1/consommation/conversions";
    private final UUID tenant = UUID.randomUUID();
    private final String parametreur = Jetons.porteur(tenant, "consommation.lire", "consommation.parametrer");

    @Test
    void doitDefinirPuisListerLaConversion() throws Exception {
        // Arrange
        definir(parametreur, "{\"uniteSource\": \"MG\", \"uniteCible\": \"G\", \"facteur\": 0.001}")
                .andExpect(status().isCreated()).andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.id").isNotEmpty());
        definir(parametreur, "{\"uniteSource\": \"UI\", \"uniteCible\": \"MU\", \"facteur\": 0.000001}");

        // Act
        ResultActions reponse = mvc.perform(get(CONVERSIONS).header(HttpHeaders.AUTHORIZATION, parametreur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[*].uniteSource").value(contains("MG", "UI")))
                .andExpect(jsonPath("$.elements[0].uniteCible").value("G"))
                .andExpect(jsonPath("$.elements[0].facteur").value(0.001));
    }

    @Test
    void doitRefuserLaRedefinitionDansLAutreSens() throws Exception {
        // Arrange
        definir(parametreur, "{\"uniteSource\": \"MG\", \"uniteCible\": \"G\", \"facteur\": 0.001}");

        // Act
        ResultActions reponse = definir(parametreur, "{\"uniteSource\": \"G\", \"uniteCible\": \"MG\", \"facteur\": 1000}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("consommation.conversion.deja-definie"));
    }

    @Test
    void doitRefuserChaqueChampInvalide() throws Exception {
        // Act
        ResultActions reponse = definir(parametreur, "{\"uniteSource\": \"mg\", \"facteur\": -1}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(contains("uniteSource", "uniteCible", "facteur")));
    }

    @Test
    void doitReserverLaDefinitionAuParametrage() throws Exception {
        // Arrange
        String lecteur = Jetons.porteur(tenant, "consommation.lire");

        // Act
        ResultActions reponse = definir(lecteur, "{\"uniteSource\": \"MG\", \"uniteCible\": \"G\", \"facteur\": 0.001}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitAccepterLePlusGrandFacteurQueLaColonneConserve() throws Exception {
        // Act
        ResultActions reponse = definir(parametreur,
                "{\"uniteSource\": \"MU\", \"uniteCible\": \"UI\", \"facteur\": 999999999999.999999999999}");

        // Assert
        reponse.andExpect(status().isCreated());
    }

    @Test
    void doitRefuserUnFacteurALaBorneDeLaColonne() throws Exception {
        // Act
        ResultActions reponse = definir(parametreur, "{\"uniteSource\": \"MU\", \"uniteCible\": \"UI\", \"facteur\": 1000000000000}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("facteur"))
                .andExpect(jsonPath("$.erreurs[0].code").value("consommation.conversion.facteur-invalide"));
    }

    private ResultActions definir(String jeton, String corps) throws Exception {
        return mvc.perform(post(CONVERSIONS).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content(corps));
    }
}
