package ca.vinaitsolution.vinamedic.integration.api;

import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** ST-10 de bout en bout sur PostgreSQL : rapport de réconciliation (CA-1), rejeu sans doublon (CA-2), rejet motivé (CA-3), isolation (CA-T). */
class LotMigrationControllerTest extends IntegrationPostgres {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String LOTS = "/api/v1/integration/connecteurs/CLINIBASE-HULL/lots";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "integration.lire", "integration.administrer", "integration.migrer",
            "referentiel.administrer", "organisation.lire", "organisation.administrer", "patient.lire", "patient.creer", "parcours.lire");
    private final String lot = String.join("\n", "FHS|^~\\&|CLINIBASE", Hl7Fabrique.adt("A01", "HIST-1").texte(),
            Hl7Fabrique.adt("A01", "HIST-2").unite("XX").visite("V-2").texte(), "FTS|1");

    @BeforeEach
    void configurerLeTenant() throws Exception {
        envoyer("/api/v1/referentiels/types-identifiant", "{\"code\": \"DOSSIER\", \"libelles\": {\"fr-CA\": \"Dossier\"}, \"portee\": "
                + "\"INSTALLATION\", \"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", \"caracteresVisibles\": 2, "
                + "\"estUnique\": true, \"exigeMotifDemasquage\": false}").andExpect(status().isCreated());
        envoyer("/api/v1/referentiels/types-identifiant", "{\"code\": \"NAM\", \"libelles\": {\"fr-CA\": \"NAM\"}, \"portee\": \"LOCATAIRE\", "
                + "\"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", \"caracteresVisibles\": 4, \"estUnique\": false, "
                + "\"exigeMotifDemasquage\": false}").andExpect(status().isCreated());
        String installation = JsonPath.read(envoyer("/api/v1/installations", "{\"code\": \"HULL\", \"nom\": \"Hôpital de Hull\", "
                + "\"activeDu\": \"2020-01-01\"}").andReturn().getResponse().getContentAsString(), "$.id");
        envoyer("/api/v1/installations/" + installation + "/unites", "{\"code\": \"URG\", \"nom\": \"Urgence\"}").andExpect(status().isCreated());
        envoyer("/api/v1/integration/connecteurs", "{\"code\": \"CLINIBASE-HULL\", \"nom\": \"Clinibase\", \"systemeSource\": \"CLINIBASE\", "
                + "\"installationId\": \"" + installation + "\", \"typeDossier\": \"DOSSIER\", \"typeProvincial\": \"NAM\"}")
                .andExpect(status().isCreated());
    }

    private ResultActions envoyer(String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions charger(String jeton) throws Exception {
        return mvc.perform(post(LOTS).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content(JSON.writeValueAsString(Map.of("contenu", lot))));
    }

    @Test
    void doitProduireLeRapportDeReconciliationDuLot() throws Exception {
        // Act
        ResultActions reponse = charger(administrateur);

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(jsonPath("$.lus").value(2)).andExpect(jsonPath("$.traites").value(1))
                .andExpect(jsonPath("$.rejetes").value(1)).andExpect(jsonPath("$.tauxRejet").value(50.0))
                .andExpect(jsonPath("$.causes[0].code").value("integration.unite-inconnue"))
                .andExpect(jsonPath("$.causes[0].echantillons[0]").value("HIST-2"));
    }

    @Test
    void doitCompterLesDoublonsAuRejeuEtConserverLesRapports() throws Exception {
        // Arrange
        charger(administrateur).andExpect(status().isCreated());

        // Act
        ResultActions rejeu = charger(administrateur);

        // Assert
        rejeu.andExpect(jsonPath("$.doublons").value(1)).andExpect(jsonPath("$.traites").value(0));
        mvc.perform(get("/api/v1/integration/lots").header(HttpHeaders.AUTHORIZATION, administrateur))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2)).andExpect(jsonPath("$.elements[0].doublons").value(1));
    }

    @Test
    void doitIsolerLesRapportsEtExigerLaPermissionDeMigrer() throws Exception {
        // Arrange
        charger(administrateur).andExpect(status().isCreated());
        String autreTenant = Jetons.porteur(UUID.randomUUID(), "integration.migrer");

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/integration/lots").header(HttpHeaders.AUTHORIZATION, autreTenant));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
        charger(Jetons.porteur(locataire, "integration.recevoir")).andExpect(status().isForbidden());
        mvc.perform(post(LOTS).header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON)
                .content("{\"contenu\": \"FHS|x\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("integration.lot.vide"));
    }
}
