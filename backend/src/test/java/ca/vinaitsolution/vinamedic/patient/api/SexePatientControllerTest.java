package ca.vinaitsolution.vinamedic.patient.api;

import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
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

/**
 * ST-13 bis de bout en bout sur PostgreSQL réel : catalogue des sexes désigné, sexe saisi (CA-1, CA-2), sexe transmis par PID-8 et
 * traduit (CA-3) ou mis en exception (CA-4), permissions, autre tenant (CA-T).
 */
class SexePatientControllerTest extends IntegrationPostgres {

    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String PATIENTS = "/api/v1/patients";
    private static final String PARAMETRES = PATIENTS + "/parametres";
    private static final String DESIGNATIONS = "/api/v1/referentiels/designations";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "integration.lire", "integration.administrer",
            "referentiel.lire", "referentiel.administrer", "organisation.lire", "organisation.administrer", "patient.lire",
            "patient.creer");
    private final String conseillere = Jetons.porteur(locataire, "patient.lire", "patient.creer");
    private String sexes;
    private String feminin;

    @BeforeEach
    void configurerLeTenant() throws Exception {
        envoyer(administrateur, "/api/v1/referentiels/types-identifiant", "{\"code\": \"DOSSIER\", \"libelles\": {\"fr-CA\": \"Dossier\"}, "
                + "\"portee\": \"INSTALLATION\", \"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", "
                + "\"caracteresVisibles\": 2, \"estUnique\": true, \"exigeMotifDemasquage\": false}");
        String installation = idCree(envoyer(administrateur, "/api/v1/installations",
                "{\"code\": \"HULL\", \"nom\": \"Hôpital de Hull\", \"activeDu\": \"2020-01-01\"}"));
        idCree(envoyer(administrateur, "/api/v1/installations/" + installation + "/unites", "{\"code\": \"URG\", \"nom\": \"Urgence\"}"));
        idCree(envoyer(administrateur, "/api/v1/integration/connecteurs", "{\"code\": \"CLINIBASE-HULL\", \"nom\": \"ADT\", "
                + "\"systemeSource\": \"CLINIBASE\", \"installationId\": \"" + installation + "\", \"typeDossier\": \"DOSSIER\"}"));
        sexes = idCree(envoyer(administrateur, CATALOGUES, "{\"code\": \"sexe\", \"libelles\": {\"fr-CA\": \"Sexes\"}}"));
        feminin = idCree(envoyer(administrateur, CATALOGUES + "/" + sexes + "/valeurs", "{\"code\": \"F\", \"libelles\": {\"fr-CA\": "
                + "\"Féminin\"}, \"ordre\": 1, \"effetDu\": \"2020-01-01\"}"));
        idCree(envoyer(administrateur, CATALOGUES + "/" + sexes + "/correspondances", "{\"systemeSource\": \"CLINIBASE\", "
                + "\"codeSource\": \"F\", \"valeurId\": \"" + feminin + "\", \"effetDu\": \"2020-01-01\"}"));
        envoyer(administrateur, DESIGNATIONS, "{\"role\": \"patient.sexe\", \"catalogueId\": \"" + sexes + "\"}")
                .andExpect(status().isNoContent());
    }

    @Test
    void doitAfficherLeSexeSaisiSurLaFiche() throws Exception {
        // Arrange
        String patient = idCree(creer(feminin));

        // Act
        ResultActions fiche = lire(conseillere, PATIENTS + "/" + patient);

        // Assert
        fiche.andExpect(status().isOk()).andExpect(jsonPath("$.sexeId").value(feminin));
    }

    @Test
    void doitRefuserUnSexeHorsDuCatalogue() throws Exception {
        // Act
        ResultActions reponse = creer(UUID.randomUUID().toString());

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("sexe"))
                .andExpect(jsonPath("$.erreurs[0].code").value("patient.sexe-inconnu"));
    }

    @Test
    void doitTraduireLeSexeTransmisParHl7() throws Exception {
        // Act
        recevoir(Hl7Fabrique.adt("A01", "ADT-1").texte()).andExpect(jsonPath("$.statut").value("TRAITE"));

        // Assert
        String patient = proprietaire().sql("SELECT id::text FROM patient.patient WHERE locataire_id = :locataire")
                .param("locataire", locataire).query(String.class).single();
        lire(conseillere, PATIENTS + "/" + patient).andExpect(jsonPath("$.sexeId").value(feminin));
    }

    @Test
    void doitMettreEnExceptionUnSexeSansCorrespondance() throws Exception {
        // Arrange
        String message = Hl7Fabrique.adt("A01", "ADT-2").texte().replace("||19850412|F", "||19850412|Z");

        // Act
        ResultActions reponse = recevoir(message);

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("EXCEPTION")).andExpect(jsonPath("$.motif").value("patient.sexe-sans-correspondance"));
    }

    @Test
    void doitProposerLesSexesDuCatalogueDesigne() throws Exception {
        // Act
        ResultActions reponse = lire(conseillere, PARAMETRES);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.catalogueSexesId").value(sexes))
                .andExpect(jsonPath("$.sexes", hasSize(1))).andExpect(jsonPath("$.sexes[0].code").value("F"))
                .andExpect(jsonPath("$.sexes[0].estEnVigueur").value(true));
    }

    @Test
    void doitReserverLaDesignationALAdministration() throws Exception {
        // Act
        ResultActions reponse = envoyer(conseillere, DESIGNATIONS, "{\"role\": \"patient.sexe\", \"catalogueId\": \"" + sexes + "\"}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserUnCatalogueInconnu() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, DESIGNATIONS, "{\"role\": \"patient.sexe\", \"catalogueId\": \"" + UUID.randomUUID() + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("catalogueId"));
    }

    @Test
    void doitNeRienMontrerAUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = lire(Jetons.porteur(UUID.randomUUID(), "patient.lire"), PARAMETRES);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.catalogueSexesId").doesNotExist())
                .andExpect(jsonPath("$.sexes", hasSize(0)));
    }

    private ResultActions creer(String sexe) throws Exception {
        return envoyer(conseillere, PATIENTS, "{\"nom\": \"Tremblay\", \"prenom\": \"Jeanne\", \"dateNaissance\": \"1985-04-12\", "
                + "\"identifiants\": [], \"sexeId\": \"" + sexe + "\"}");
    }

    private ResultActions recevoir(String contenu) throws Exception {
        return mvc.perform(post("/api/v1/integration/connecteurs/CLINIBASE-HULL/messages")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "integration.recevoir"))
                .contentType(MediaType.TEXT_PLAIN).content(contenu));
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
