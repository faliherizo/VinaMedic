package ca.vinaitsolution.vinamedic.patient.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import ca.vinaitsolution.vinamedic.patient.application.port.DonneesDeclarationPatient;
import ca.vinaitsolution.vinamedic.patient.application.vue.DonneesDeclarationVue;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Port publié des données de déclaration (ST-07 c, A-15) sur PostgreSQL réel : dossier de l'installation déchiffré (valeur normalisée), naissance,
 * code du sexe du catalogue désigné ; autre installation sans dossier ; patient d'un autre tenant introuvable.
 */
class DonneesDeclarationPatientAdaptateurTest extends IntegrationPostgres {

    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    @Autowired
    private DonneesDeclarationPatient donnees;

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "integration.administrer", "referentiel.lire", "referentiel.administrer",
            "organisation.administrer");
    private String installation;
    private String patient;

    @BeforeEach
    void admettreUnePatiente() throws Exception {
        envoyer("/api/v1/referentiels/types-identifiant", "{\"code\": \"DOSSIER\", \"libelles\": {\"fr-CA\": \"Dossier\"}, "
                + "\"portee\": \"INSTALLATION\", \"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", "
                + "\"caracteresVisibles\": 2, \"estUnique\": true, \"exigeMotifDemasquage\": false}");
        installation = id(envoyer("/api/v1/installations", "{\"code\": \"HULL\", \"nom\": \"Hôpital de Hull\", \"activeDu\": \"2020-01-01\"}"));
        id(envoyer("/api/v1/installations/" + installation + "/unites", "{\"code\": \"URG\", \"nom\": \"Urgence\"}"));
        id(envoyer("/api/v1/integration/connecteurs", "{\"code\": \"CLINIBASE-HULL\", \"nom\": \"ADT\", \"systemeSource\": \"CLINIBASE\", "
                + "\"installationId\": \"" + installation + "\", \"typeDossier\": \"DOSSIER\"}"));
        mvc.perform(post("/api/v1/integration/connecteurs/CLINIBASE-HULL/messages")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "integration.recevoir"))
                .contentType(MediaType.TEXT_PLAIN).content(Hl7Fabrique.adt("A01", "ADT-1").texte()));
        patient = proprietaire().sql("SELECT id::text FROM patient.patient WHERE locataire_id = ?").param(locataire).query(String.class).single();
    }

    @Test
    void doitRendreLeDossierDeLInstallationLaNaissanceEtLeCodeDuSexe() throws Exception {
        // Arrange
        String catalogue = id(envoyer(CATALOGUES, "{\"code\": \"sexe\", \"libelles\": {\"fr-CA\": \"Sexe\"}}"));
        String feminin = id(envoyer(CATALOGUES + "/" + catalogue + "/valeurs", "{\"code\": \"F\", \"libelles\": {\"fr-CA\": \"Féminin\"}, "
                + "\"ordre\": 1, \"effetDu\": \"2020-01-01\"}"));
        envoyer("/api/v1/referentiels/designations", "{\"role\": \"patient.sexe\", \"catalogueId\": \"" + catalogue + "\"}");
        proprietaire().sql("UPDATE patient.patient SET sexe_id = ?::uuid WHERE locataire_id = ?").param(feminin).param(locataire).update();

        // Act
        Optional<DonneesDeclarationVue> lues = donnees.donnees(new LocataireId(locataire), patient, Optional.of(installation));

        // Assert
        assertThat(lues).get().satisfies(vue -> {
            assertThat(vue.dossier()).contains("H123");
            assertThat(vue.dateNaissance()).isEqualTo(LocalDate.of(1985, 4, 12));
            assertThat(vue.sexe()).contains("F");
            assertThat(vue.toString()).doesNotContain("H123");
        });
    }

    @Test
    void doitRendreSansDossierNiSexeHorsDeLInstallationEtSansDesignation() {
        // Act
        Optional<DonneesDeclarationVue> lues = donnees.donnees(new LocataireId(locataire), patient, Optional.of(UUID.randomUUID().toString()));

        // Assert
        assertThat(lues).get().satisfies(vue -> {
            assertThat(vue.dossier()).isEmpty();
            assertThat(vue.sexe()).isEmpty();
        });
        assertThat(donnees.donnees(new LocataireId(locataire), patient, Optional.empty())).get()
                .extracting(DonneesDeclarationVue::dossier).isEqualTo(Optional.empty());
    }

    @Test
    void doitIgnorerLePatientDUnAutreTenant() {
        // Act
        Optional<DonneesDeclarationVue> lues = donnees.donnees(new LocataireId(UUID.randomUUID()), patient, Optional.of(installation));

        // Assert
        assertThat(lues).isEmpty();
    }

    private ResultActions envoyer(String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String id(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id");
    }
}
