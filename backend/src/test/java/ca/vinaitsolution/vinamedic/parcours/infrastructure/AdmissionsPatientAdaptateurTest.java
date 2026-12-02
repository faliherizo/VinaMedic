package ca.vinaitsolution.vinamedic.parcours.infrastructure;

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
import ca.vinaitsolution.vinamedic.parcours.application.port.AdmissionsPatient;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AdmissionEnCoursVue;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Port publié de l'admission en cours (VM-13, EF-16) sur PostgreSQL réel : numéro de visite et installation, rien hors séjour. */
class AdmissionsPatientAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private AdmissionsPatient admissions;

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

    @Test
    void doitRendreLeNumeroDeVisiteEtLInstallationDuSejourEnCours() {
        // Act
        Optional<AdmissionEnCoursVue> admission = admissions.enCoursLe(new LocataireId(locataire), patient, LocalDateTime.now().plusDays(1));

        // Assert
        assertThat(admission).get().satisfies(vue -> {
            assertThat(vue.numeroVisite()).isNotBlank();
            assertThat(vue.installationId()).hasToString(installation);
            assertThat(vue.toString()).doesNotContain(vue.numeroVisite());
        });
    }

    @Test
    void doitNeRienRendreAvantLAdmissionNiPourUnAutreTenant() {
        // Act
        Optional<AdmissionEnCoursVue> avant = admissions.enCoursLe(new LocataireId(locataire), patient, LocalDateTime.of(1990, 1, 1, 0, 0));

        // Assert
        assertThat(avant).isEmpty();
        assertThat(admissions.enCoursLe(new LocataireId(UUID.randomUUID()), patient, LocalDateTime.now())).isEmpty();
    }
}
