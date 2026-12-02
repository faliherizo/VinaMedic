package ca.vinaitsolution.vinamedic.patient.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import ca.vinaitsolution.vinamedic.patient.application.port.DonneesNotePatient;
import ca.vinaitsolution.vinamedic.patient.application.vue.DonneesNoteVue;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Port publié des données d'une note (VM-13, EF-16) sur PostgreSQL réel : identité, dossier de l'installation et identifiant du type
 * désigné comme NAM déchiffrés, libellés du sexe ; sans installation ni type, rien n'est déchiffré ; usager d'un autre tenant introuvable.
 */
class DonneesNotePatientAdaptateurTest extends IntegrationPostgres {

    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    @Autowired
    private DonneesNotePatient donnees;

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

    private ResultActions envoyer(String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String id(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String typeDossier() {
        return proprietaire().sql("SELECT id::text FROM referentiel.type_identifiant WHERE locataire_id = ? AND code = 'DOSSIER'")
                .param(locataire).query(String.class).single();
    }

    @Test
    void doitRendreIdentiteDossierNamEtLibellesDuSexe() throws Exception {
        // Arrange
        String catalogue = id(envoyer(CATALOGUES, "{\"code\": \"sexe\", \"libelles\": {\"fr-CA\": \"Sexe\"}}"));
        String feminin = id(envoyer(CATALOGUES + "/" + catalogue + "/valeurs", "{\"code\": \"F\", \"libelles\": {\"fr-CA\": \"Féminin\", "
                + "\"en-CA\": \"Female\"}, \"ordre\": 1, \"effetDu\": \"2020-01-01\"}"));
        envoyer("/api/v1/referentiels/designations", "{\"role\": \"patient.sexe\", \"catalogueId\": \"" + catalogue + "\"}");
        proprietaire().sql("UPDATE patient.patient SET sexe_id = ?::uuid WHERE locataire_id = ?").param(feminin).param(locataire).update();

        // Act
        Optional<DonneesNoteVue> lues = donnees.donnees(new LocataireId(locataire), patient, Optional.of(installation),
                Optional.of(typeDossier()));

        // Assert
        assertThat(lues).get().satisfies(vue -> {
            assertThat(vue.dossier()).contains("H123");
            assertThat(vue.assuranceMaladie()).contains("H123");
            assertThat(vue.dateNaissance()).isEqualTo(LocalDate.of(1985, 4, 12));
            assertThat(vue.nom()).isNotBlank();
            assertThat(vue.sexe()).containsEntry("fr-CA", "Féminin").containsEntry("en-CA", "Female");
            assertThat(vue.toString()).doesNotContain("H123");
        });
    }

    @Test
    void doitNeRienDechiffrerSansInstallationNiTypeEtTaireLeSexeSansDesignation() {
        // Act
        Optional<DonneesNoteVue> lues = donnees.donnees(new LocataireId(locataire), patient, Optional.empty(), Optional.empty());

        // Assert
        assertThat(lues).get().satisfies(vue -> {
            assertThat(vue.dossier()).isEmpty();
            assertThat(vue.assuranceMaladie()).isEmpty();
            assertThat(vue.sexe()).isEmpty();
        });
        assertThat(donnees.donnees(new LocataireId(UUID.randomUUID()), patient, Optional.empty(), Optional.empty())).isEmpty();
    }
}
