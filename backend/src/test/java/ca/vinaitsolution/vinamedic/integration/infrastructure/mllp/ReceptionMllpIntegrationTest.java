package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import ca.vinaitsolution.vinamedic.integration.infrastructure.mllp.adaptateur.EcouteurMllpAdaptateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

import java.io.IOException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * ST-15 de bout en bout sur PostgreSQL réel (rôle applicatif, RLS) : un écouteur en clair sur port éphémère, déclaré par la configuration
 * de l'installation pour un tenant fixe ; le message MLLP passe par la réception de ST-01 et ses transactions (CA-1), l'écouteur est
 * visible du seul tenant concerné (règle 11).
 */
@TestPropertySource(properties = {
    "vinamedic.integration.mllp.ecouteurs[0].port=0",
    "vinamedic.integration.mllp.ecouteurs[0].locataire=" + ReceptionMllpIntegrationTest.TENANT,
    "vinamedic.integration.mllp.ecouteurs[0].connecteur=" + ReceptionMllpIntegrationTest.CONNECTEUR,
    "vinamedic.integration.mllp.ecouteurs[0].tls.actif=false",
    "vinamedic.integration.mllp.ecouteurs[0].adresses-autorisees[0]=127.0.0.0/8"})
class ReceptionMllpIntegrationTest extends IntegrationPostgres {

    static final String TENANT = "0f3c2b1a-5150-4000-8000-00000000a15f";
    static final String CONNECTEUR = "MLLP-HULL";
    private static final UUID LOCATAIRE = UUID.fromString(TENANT);

    private final String administrateur = Jetons.porteur(LOCATAIRE, "integration.lire", "integration.administrer",
            "referentiel.administrer", "organisation.lire", "organisation.administrer");
    private ClientMllp client;

    @Autowired
    private EcouteurMllpAdaptateur ecouteurs;

    @AfterEach
    void fermer() throws IOException {
        if (client != null) {
            client.close();
        }
    }

    @Test
    void doitAppliquerUnA01RecuParMllpDansLeTenantDeLEcouteur() throws Exception {
        // Arrange
        configurerLeTenant();
        client = ClientMllp.ouvrir(ecouteurs.ecouteurs(new LocataireId(LOCATAIRE)).getFirst().port());
        client.envoyer(Hl7Fabrique.adt("A01", "MLLP-0001").texte());

        // Act
        String accuse = client.accuse();

        // Assert
        assertThat(accuse).contains("MSA|AA|MLLP-0001|");
        assertThat(proprietaire().sql("SELECT statut FROM integration.message WHERE locataire_id = :locataire AND controle = 'MLLP-0001'")
                .param("locataire", LOCATAIRE).query(String.class).list()).containsExactly("TRAITE");
    }

    @Test
    void doitMontrerLEcouteurAuTenantConcerne() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/integration/ecouteurs").header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[0].connecteur").value(CONNECTEUR))
                .andExpect(jsonPath("$[0].chiffre").value(false)).andExpect(jsonPath("$[0].aLEcoute").value(true));
    }

    @Test
    void neDoitPasMontrerLEcouteurAUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/integration/ecouteurs")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "integration.lire")));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void doitRefuserLaListeDesEcouteursSansLaPermissionDeLecture() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/integration/ecouteurs")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(LOCATAIRE, "integration.recevoir")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaListeDesEcouteursSansJeton() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/integration/ecouteurs"));

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    /** Types d'identifiant, installation HULL, unité URG et connecteur de l'écouteur, dans le tenant de l'écouteur. */
    private void configurerLeTenant() throws Exception {
        envoyer("/api/v1/referentiels/types-identifiant", "{\"code\": \"DOSSIER\", \"libelles\": {\"fr-CA\": \"Dossier\"}, \"portee\": "
                + "\"INSTALLATION\", \"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", \"caracteresVisibles\": 2, "
                + "\"estUnique\": true, \"exigeMotifDemasquage\": false}");
        envoyer("/api/v1/referentiels/types-identifiant", "{\"code\": \"NAM\", \"libelles\": {\"fr-CA\": \"NAM\"}, \"portee\": \"LOCATAIRE\", "
                + "\"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", \"caracteresVisibles\": 4, \"estUnique\": false, "
                + "\"exigeMotifDemasquage\": false}");
        String installation = idCree(envoyer("/api/v1/installations", "{\"code\": \"HULL\", \"nom\": \"Hôpital de Hull\", \"activeDu\": "
                + "\"2020-01-01\"}"));
        envoyer("/api/v1/installations/" + installation + "/unites", "{\"code\": \"URG\", \"nom\": \"Urgence\"}");
        envoyer("/api/v1/integration/connecteurs", "{\"code\": \"" + CONNECTEUR + "\", \"nom\": \"Clinibase\", \"systemeSource\": "
                + "\"CLINIBASE\", \"installationId\": \"" + installation + "\", \"typeDossier\": \"DOSSIER\", \"typeProvincial\": \"NAM\"}");
    }

    private ResultActions envoyer(String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON)
                .content(corps)).andExpect(status().isCreated());
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id");
    }
}
