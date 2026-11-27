package ca.vinaitsolution.vinamedic.documentation;

import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Normes §5 et §6.4 : le contrat versionné {@code docs/api/openapi.json} est celui du code (régénération explicite :
 * {@code -Dopenapi.regenerer=true}), et chaque opération a sa ligne d'engagement dans {@code docs/performance/sli-slo-sla.md}.
 */
class ContratApiDocumentationTest extends IntegrationPostgres {

    private static final Path CONTRAT = Path.of("..", "docs", "api", "openapi.json");
    private static final Path ENGAGEMENTS = Path.of("..", "docs", "performance", "sli-slo-sla.md");
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void doitVersionnerLeContratProduitParLeCode() throws Exception {
        // Arrange
        String produit = contratProduit();
        regenererSiDemande(produit);

        // Act
        JsonNode versionne = JSON.readTree(Files.readString(CONTRAT, StandardCharsets.UTF_8));

        // Assert
        assertThat(versionne).isEqualTo(JSON.readTree(produit));
    }

    @Test
    void doitEngagerChaqueOperationDansLeDocumentDesSlo() throws Exception {
        // Arrange
        String engagements = Files.readString(ENGAGEMENTS, StandardCharsets.UTF_8);

        // Act
        List<String> operations = operations(JSON.readTree(contratProduit()));

        // Assert
        assertThat(operations).isNotEmpty()
                .allSatisfy(operation -> assertThat(engagements).contains("`" + operation + "`"));
    }

    private String contratProduit() throws Exception {
        return mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static List<String> operations(JsonNode contrat) {
        List<String> operations = new ArrayList<>();
        contrat.get("paths").properties().forEach(chemin -> chemin.getValue().propertyNames()
                .forEach(methode -> operations.add(methode.toUpperCase() + " " + chemin.getKey())));
        return operations;
    }

    private static void regenererSiDemande(String produit) throws IOException {
        if (Boolean.getBoolean("openapi.regenerer")) {
            Files.writeString(CONTRAT, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(JSON.readTree(produit))
                    + "\n", StandardCharsets.UTF_8);
        }
    }
}
