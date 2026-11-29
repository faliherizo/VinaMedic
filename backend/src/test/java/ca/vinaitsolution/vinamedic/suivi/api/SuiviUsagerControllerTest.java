package ca.vinaitsolution.vinamedic.suivi.api;

import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Suivi des usagers contre PostgreSQL réel (VM-09, CA-7) : prise en charge et transfert journalisés au journal chaîné, destinataire
 * habilité, version lue exigée (428, 409), permission distincte, usager d'un autre tenant introuvable.
 */
class SuiviUsagerControllerTest extends IntegrationPostgres {

    private static final String GERER = "suivi.listes-travail.gerer";
    private static final String TRANSFERER = "suivi.suivis.transferer";

    private final UUID locataire = UUID.randomUUID();
    private final UUID patient = UUID.randomUUID();
    private final String pharmacienne = Jetons.porteur(locataire, GERER, TRANSFERER);
    private final String collegue = Jetons.porteur(locataire, GERER);
    private final String gestionnaire = Jetons.porteur(locataire, "audit.lire");

    @BeforeEach
    void inscrireLUsager() {
        proprietaire().sql("INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, etat_identite) "
                + "VALUES (?, ?, 'Fictif', 'Usager', 'FICTIF', DATE '1950-01-01', 'PROVISOIRE')").params(locataire, patient).update();
    }

    @Test
    void doitPrendreEnChargeLeSuiviPourSoiEtLeJournaliser() throws Exception {
        // Act
        ResultActions reponse = ecrire(post(suivi()), pharmacienne, null, "");

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""));
        mvc.perform(get(suivi()).header(HttpHeaders.AUTHORIZATION, pharmacienne)).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"0\"")).andExpect(jsonPath("$.estSuivi").value(true))
                .andExpect(jsonPath("$.estMoi").value(true)).andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.responsable").value("Utilisateur de test"));
        assertThat(journal()).singleElement().satisfies(entree -> {
            assertThat(entree.get("objet")).isEqualTo(patient.toString());
            assertThat(entree.get("contenu").toString()).contains(Jetons.sujet(GERER, TRANSFERER)).doesNotContain("Fictif");
        });
    }

    @Test
    void doitTransfererLeSuiviAUnePersonneHabiliteeEtLeJournaliserDansLaTransaction() throws Exception {
        // Arrange
        ecrire(post(suivi()), pharmacienne, null, "").andExpect(status().isCreated());

        // Act
        ResultActions reponse = ecrire(put(suivi()), pharmacienne, "\"0\"", "{\"destinataireId\":\"" + utilisateur(GERER) + "\"}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        mvc.perform(get(suivi()).header(HttpHeaders.AUTHORIZATION, pharmacienne)).andExpect(jsonPath("$.estMoi").value(false))
                .andExpect(jsonPath("$.version").value(1));
        mvc.perform(get(suivi()).header(HttpHeaders.AUTHORIZATION, collegue)).andExpect(status().isOk())
                .andExpect(jsonPath("$.estMoi").value(true));
        assertThat(journal()).hasSize(2).last().satisfies(entree -> assertThat(entree.get("contenu").toString())
                .contains("\"de\"", Jetons.sujet(GERER)));
    }

    @Test
    void doitConfierLaPriseEnChargeAUnePersonneHabilitee() throws Exception {
        // Act
        ResultActions reponse = ecrire(post(suivi()), pharmacienne, null, "{\"destinataireId\":\"" + utilisateur(GERER) + "\"}");

        // Assert
        reponse.andExpect(status().isCreated());
        mvc.perform(get(suivi()).header(HttpHeaders.AUTHORIZATION, collegue)).andExpect(jsonPath("$.estMoi").value(true));
    }

    @Test
    void doitRefuserUnDestinataireNonHabiliteSansRienJournaliser() throws Exception {
        // Arrange
        ecrire(post(suivi()), pharmacienne, null, "").andExpect(status().isCreated());
        UUID nonHabilite = utilisateur("audit.lire");

        // Act
        ResultActions reponse = ecrire(put(suivi()), pharmacienne, "\"0\"", "{\"destinataireId\":\"" + nonHabilite + "\"}");

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("suivi.suivi.destinataire-non-habilite"));
        assertThat(journal()).hasSize(1);
    }

    @Test
    void doitRefuserUnTransfertConcurrentEnNommantSonAuteur() throws Exception {
        // Arrange
        ecrire(post(suivi()), pharmacienne, null, "").andExpect(status().isCreated());
        ecrire(put(suivi()), pharmacienne, "\"0\"", "{\"destinataireId\":\"" + utilisateur(GERER) + "\"}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = ecrire(put(suivi()), pharmacienne, "\"0\"", "{\"destinataireId\":\"" + utilisateur(GERER, TRANSFERER)
                + "\"}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.auteur").value("Utilisateur de test"));
    }

    @Test
    void doitRefuserDeTransfererAuResponsableActuel() throws Exception {
        // Arrange
        ecrire(post(suivi()), pharmacienne, null, "").andExpect(status().isCreated());

        // Act
        ResultActions reponse = ecrire(put(suivi()), pharmacienne, "\"0\"", "{\"destinataireId\":\"" + utilisateur(GERER, TRANSFERER)
                + "\"}");

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("suivi.suivi.destinataire-identique"));
    }

    @Test
    void doitExigerLaVersionEtLeDestinataireDuTransfert() throws Exception {
        // Arrange
        ecrire(post(suivi()), pharmacienne, null, "").andExpect(status().isCreated());

        // Act
        ResultActions reponse = ecrire(put(suivi()), pharmacienne, null, "{\"destinataireId\":\"" + utilisateur(GERER) + "\"}");

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
        ecrire(put(suivi()), pharmacienne, "\"0\"", "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("destinataireId"));
    }

    @Test
    void doitRefuserUneSecondePriseEnChargeEtLeTransfertDUnUsagerNonSuivi() throws Exception {
        // Arrange
        ecrire(post(suivi()), pharmacienne, null, "").andExpect(status().isCreated());

        // Act
        ResultActions reponse = ecrire(post(suivi()), pharmacienne, null, "");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("suivi.suivi.deja-pris-en-charge"));
        UUID autre = UUID.randomUUID();
        ecrire(put("/api/v1/patients/" + autre + "/suivi"), pharmacienne, "\"0\"", "{\"destinataireId\":\"" + utilisateur(GERER)
                + "\"}").andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("suivi.suivi-introuvable"));
    }

    @Test
    void doitRendreUnUsagerNonSuiviSansEtiquetteEtTaireUnUsagerDUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(suivi()).header(HttpHeaders.AUTHORIZATION, collegue));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.estSuivi").value(false)).andExpect(header().doesNotExist(HttpHeaders.ETAG));
        mvc.perform(get(suivi()).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), GERER)))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("suivi.patient-introuvable"));
    }

    @Test
    void doitReserverLaPriseEnChargeEtLeTransfertALaPermission() throws Exception {
        // Act
        ResultActions reponse = ecrire(post(suivi()), collegue, null, "");

        // Assert
        reponse.andExpect(status().isForbidden());
        mvc.perform(get(suivi()).header(HttpHeaders.AUTHORIZATION, gestionnaire)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/suivi/destinataires").header(HttpHeaders.AUTHORIZATION, collegue)).andExpect(status().isForbidden());
    }

    @Test
    void doitListerLesDestinatairesHabilitesParNomSansLeurSujet() throws Exception {
        // Arrange
        UUID habilite = utilisateur(GERER);
        utilisateur("audit.lire");

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/suivi/destinataires?page=1&taille=50").header(HttpHeaders.AUTHORIZATION,
                pharmacienne));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[*].id", org.hamcrest.Matchers.hasItem(habilite.toString())))
                .andExpect(jsonPath("$.elements[0].sujet").doesNotExist())
                .andExpect(jsonPath("$.elements[*].nom", contains("Utilisateur de test", "Utilisateur de test")));
    }

    @Test
    void doitTenirPourIntrouvableLeSuiviDUnUsagerHorsDeLaPorteeDInstallation() throws Exception {
        // Arrange
        admettreA(UUID.randomUUID());
        String ailleurs = Jetons.porteurLimite(locataire, UUID.randomUUID(), GERER, TRANSFERER);

        // Act
        ResultActions reponse = mvc.perform(get(suivi()).header(HttpHeaders.AUTHORIZATION, ailleurs));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("suivi.patient-introuvable"));
    }

    @Test
    void doitRefuserLaPriseEnChargeDUnUsagerHorsDeLaPorteeDInstallationSansRienJournaliser() throws Exception {
        // Arrange
        admettreA(UUID.randomUUID());
        String ailleurs = Jetons.porteurLimite(locataire, UUID.randomUUID(), GERER, TRANSFERER);

        // Act
        ResultActions reponse = ecrire(post(suivi()), ailleurs, null, "");

        // Assert
        reponse.andExpect(status().isNotFound());
        assertThat(journal()).isEmpty();
    }

    @Test
    void doitRefuserLeTransfertDUnUsagerHorsDeLaPorteeDInstallation() throws Exception {
        // Arrange
        admettreA(UUID.randomUUID());
        ecrire(post(suivi()), pharmacienne, null, "").andExpect(status().isCreated());
        String ailleurs = Jetons.porteurLimite(locataire, UUID.randomUUID(), GERER, TRANSFERER);

        // Act
        ResultActions reponse = ecrire(put(suivi()), ailleurs, "\"0\"", "{\"destinataireId\":\"" + utilisateur(GERER) + "\"}");

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("suivi.suivi-introuvable"));
    }

    @Test
    void doitPrendreEnChargeUnUsagerDansLaPorteeDInstallation() throws Exception {
        // Arrange
        UUID installation = UUID.randomUUID();
        admettreA(installation);
        String ici = Jetons.porteurLimite(locataire, installation, GERER, TRANSFERER);

        // Act
        ResultActions reponse = ecrire(post(suivi()), ici, null, "");

        // Assert
        reponse.andExpect(status().isCreated());
    }

    @Test
    void doitTenirPourIntrouvableLaLigneDuTempsDUnUsagerHorsDeLaPorteeSansRienConsigner() throws Exception {
        // Arrange
        admettreA(UUID.randomUUID());
        String ailleurs = Jetons.porteurLimite(locataire, UUID.randomUUID(), "suivi.ligne-temps.lire");

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/patients/" + patient + "/ligne-temps").header(HttpHeaders.AUTHORIZATION,
                ailleurs));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("suivi.patient-introuvable"));
        assertThat(proprietaire().sql("SELECT count(*) FROM audit.consultation_sensible WHERE locataire_id = ?").params(locataire)
                .query(Long.class).single()).isZero();
    }

    @Test
    void doitRefuserDeTransfererAUnDestinataireDontLaPorteeNeCouvrePasLUsager() throws Exception {
        // Arrange
        admettreA(UUID.randomUUID());
        ecrire(post(suivi()), pharmacienne, null, "").andExpect(status().isCreated());
        UUID autreInstallation = UUID.randomUUID();
        Jetons.porteurLimite(locataire, autreInstallation, GERER);
        UUID limite = proprietaire().sql("SELECT a.utilisateur_id FROM identite.attribution a WHERE a.locataire_id = ? "
                + "AND a.installation_id = ?").params(locataire, autreInstallation).query(UUID.class).single();

        // Act
        ResultActions reponse = ecrire(put(suivi()), pharmacienne, "\"0\"", "{\"destinataireId\":\"" + limite + "\"}");

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("suivi.suivi.destinataire-non-habilite"));
    }

    /** Séjour en cours de l'usager dans cette installation. */
    private void admettreA(UUID installation) {
        proprietaire().sql("INSERT INTO parcours.sejour (locataire_id, id, patient_id, installation_id, numero_visite, admis_le) "
                + "VALUES (?, ?, ?, ?, 'V-PORTEE', TIMESTAMP '2026-11-10 09:00')").params(locataire, UUID.randomUUID(), patient, installation)
                .update();
    }

    private String suivi() {
        return "/api/v1/patients/" + patient + "/suivi";
    }

    private ResultActions ecrire(MockHttpServletRequestBuilder requete, String jeton, String version, String corps) throws Exception {
        MockHttpServletRequestBuilder complete = requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content(corps);
        return mvc.perform(version == null ? complete : complete.header(HttpHeaders.IF_MATCH, version));
    }

    /** Identifiant du compte de test qui porte ces permissions (créé par {@link Jetons#porteur}). */
    private UUID utilisateur(String... permissions) {
        Jetons.porteur(locataire, permissions);
        return proprietaire().sql("SELECT id FROM identite.utilisateur WHERE locataire_id = ? AND sujet = ?")
                .params(locataire, Jetons.sujet(permissions)).query(UUID.class).single();
    }

    private List<Map<String, Object>> journal() {
        return proprietaire().sql("SELECT objet, contenu::text AS contenu FROM audit.entree_journal_configuration "
                + "WHERE locataire_id = :locataire AND domaine = 'suivi.suivi.transferer' ORDER BY version").param("locataire", locataire)
                .query().listOfRows();
    }
}
