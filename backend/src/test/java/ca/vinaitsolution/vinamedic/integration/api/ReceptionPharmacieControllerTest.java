package ca.vinaitsolution.vinamedic.integration.api;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.commande.RecevoirMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.RejouerMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RecevoirMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RejouerMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.vue.ReceptionVue;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.RejeuNonJournalise;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.doublure.RasFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-04 de bout en bout sur PostgreSQL réel : un RAS^O17 de GespharX déposé par le moteur d'interface devient une administration
 * au jour près (CA-1), un doublon MSH-10 est acquitté sans retraitement (CA-2), un code sans correspondance met le message en
 * quarantaine (CA-4) puis se rejoue après correction (CA-5), une annulation s'ajoute sans effacer (CA-6), la lecture est réservée
 * et cantonnée au tenant (CA-8). Aucun code de GespharX n'est dans le logiciel : tout est configuré ici par l'API du tenant.
 */
class ReceptionPharmacieControllerTest extends IntegrationPostgres {

    private static final String RECEPTION = "/api/v1/integration/connecteurs/GESPHARX-HULL/messages";
    private static final String EXCEPTIONS = "/api/v1/integration/exceptions";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "integration.lire", "integration.administrer",
            "referentiel.lire", "referentiel.administrer", "organisation.lire", "organisation.administrer", "patient.lire",
            "patient.creer", "pharmacie.lire", "pharmacie.administrer", "pharmacie.administration.lire");
    private final String moteur = Jetons.porteur(locataire, "integration.recevoir");
    private final String lecteurIntegration = Jetons.porteur(locataire, "integration.lire", "pharmacie.lire");

    @Autowired
    private RecevoirMessageGestionnaire reception;

    @Autowired
    private RejouerMessageGestionnaire rejeu;
    private Connection concurrente;
    private String patient;
    private String medicaments;
    private String pipTazo;

    @BeforeEach
    void configurerLeTenant() throws Exception {
        envoyer("/api/v1/referentiels/types-identifiant", "{\"code\": \"DOSSIER\", \"libelles\": {\"fr-CA\": \"Dossier\"}, "
                + "\"portee\": \"INSTALLATION\", \"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", "
                + "\"caracteresVisibles\": 2, \"estUnique\": true, \"exigeMotifDemasquage\": false}").andExpect(status().isCreated());
        envoyer("/api/v1/referentiels/types-identifiant", "{\"code\": \"NAM\", \"libelles\": {\"fr-CA\": \"NAM\"}, "
                + "\"portee\": \"LOCATAIRE\", \"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", "
                + "\"caracteresVisibles\": 4, \"estUnique\": false, \"exigeMotifDemasquage\": false}").andExpect(status().isCreated());
        String installation = idCree(envoyer("/api/v1/installations",
                "{\"code\": \"HULL\", \"nom\": \"Hôpital de Hull\", \"activeDu\": \"2020-01-01\"}"));
        idCree(envoyer("/api/v1/integration/connecteurs", "{\"code\": \"GESPHARX-HULL\", \"nom\": \"GespharX\", "
                + "\"systemeSource\": \"GESPHARX\", \"installationId\": \"" + installation + "\", \"typeDossier\": \"DOSSIER\", "
                + "\"typeProvincial\": \"NAM\"}"));
        String septIles = idCree(envoyer("/api/v1/installations",
                "{\"code\": \"SEPTILES\", \"nom\": \"Hôpital de Sept-Îles\", \"activeDu\": \"2020-01-01\"}"));
        idCree(envoyer("/api/v1/integration/connecteurs", "{\"code\": \"GESPHARX-SEPTILES\", \"nom\": \"GespharX Sept-Îles\", "
                + "\"systemeSource\": \"GESPHARX\", \"installationId\": \"" + septIles + "\", \"typeDossier\": \"DOSSIER\", "
                + "\"typeProvincial\": \"NAM\"}"));
        patient = idCree(envoyer("/api/v1/patients", "{\"nom\": \"Tremblay\", \"prenom\": \"Jeanne\", \"dateNaissance\": "
                + "\"1985-04-12\", \"identifiants\": [{\"codeType\": \"NAM\", \"valeur\": \"TREJ85041299\"}]}"));
        configurerLaPharmacie();
    }

    /** Antimicrobien PIP-TAZO, catalogues désignés (voies, unités, médicaments) et correspondances GESPHARX du tenant. */
    private void configurerLaPharmacie() throws Exception {
        idCree(envoyer("/api/v1/pharmacie/antimicrobiens", "{\"code\": \"PIP-TAZO\", \"libelles\": {\"fr-CA\": "
                + "\"Pipéracilline-tazobactam\"}, \"abreviation\": \"PIP-TAZO\", \"codeAtc\": \"J01CR05\"}"));
        String voies = catalogue("voie-administration");
        String unites = catalogue("unite-dose");
        medicaments = catalogue("medicament-antimicrobien");
        correspondance(voies, "IV", valeur(voies, "IV"));
        correspondance(unites, "g", valeur(unites, "G"));
        pipTazo = valeur(medicaments, "PIP-TAZO");
        correspondance(medicaments, "GX-PIPTAZ45", pipTazo);
        envoyer("/api/v1/referentiels/designations", "{\"role\": \"pharmacie.medicament\", \"catalogueId\": \"" + medicaments
                + "\"}").andExpect(status().is2xxSuccessful());
        mvc.perform(put("/api/v1/pharmacie/parametres").header(HttpHeaders.AUTHORIZATION, administrateur)
                .header(HttpHeaders.IF_MATCH, "\"0\"").contentType(MediaType.APPLICATION_JSON)
                .content("{\"catalogueVoiesId\": \"" + voies + "\", \"catalogueUnitesId\": \"" + unites + "\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void doitEnregistrerLAdministrationAuJourPres() throws Exception {
        // Arrange
        recevoir(RasFabrique.ras("GX-000123").texte()).andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("TRAITE"));

        // Act
        ResultActions reponse = administrations(administrateur, patient, "");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].antimicrobienCode").value("PIP-TAZO"))
                .andExpect(jsonPath("$.elements[0].libelles['fr-CA']").value("Pipéracilline-tazobactam"))
                .andExpect(jsonPath("$.elements[0].quantite").value(4.5))
                .andExpect(jsonPath("$.elements[0].unite").value("G"))
                .andExpect(jsonPath("$.elements[0].voie").value("IV"))
                .andExpect(jsonPath("$.elements[0].administreeLe").value("2026-11-27T08:00:00"))
                .andExpect(jsonPath("$.elements[0].jour").value("2026-11-27"))
                .andExpect(jsonPath("$.elements[0].frequence").value("Q8H"))
                .andExpect(jsonPath("$.elements[0].ordonnanceSource").value("ORD-77"))
                .andExpect(jsonPath("$.elements[0].identifiantSource").value("EXE-77-1"))
                .andExpect(jsonPath("$.elements[0].etat").value("EN_VIGUEUR"));
    }

    @Test
    void doitAcquitterUnDoublonMsh10SansSecondeAdministration() throws Exception {
        // Arrange
        recevoir(RasFabrique.ras("GX-000124").texte()).andExpect(status().isOk());

        // Act
        ResultActions reponse = recevoir(RasFabrique.ras("GX-000124").texte());

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("TRAITE"))
                .andExpect(jsonPath("$.doublon").value(true));
        administrations(administrateur, patient, "").andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void doitMettreEnQuarantaineUnCodeSansCorrespondanceSansRienEnregistrer() throws Exception {
        // Act
        ResultActions reponse = recevoir(RasFabrique.ras("GX-000125").medicament("GX-NOUVEAU").texte());

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("EXCEPTION"))
                .andExpect(jsonPath("$.motif").value("pharmacie.administration.medicament-sans-correspondance"));
        administrations(administrateur, patient, "").andExpect(jsonPath("$.total").value(0));
        lire(administrateur, EXCEPTIONS).andExpect(jsonPath("$.elements[0].controle").value("GX-000125"))
                .andExpect(jsonPath("$.elements[0].estRejouable").value(true));
    }

    @Test
    void doitConserverLeContenuEnQuarantaineChiffre() throws Exception {
        // Arrange
        recevoir(RasFabrique.ras("GX-000126").medicament("GX-NOUVEAU").texte()).andExpect(status().isOk());

        // Act
        List<Map<String, Object>> lignes = proprietaire().sql("SELECT contenu_chiffre FROM integration.quarantaine "
                + "WHERE locataire_id = :locataire").param("locataire", locataire).query().listOfRows();

        // Assert
        assertThat(lignes).hasSize(1);
        assertThat(lignes.getFirst().get("contenu_chiffre").toString()).doesNotContain("MSH", "TREJ85041299", "Tremblay");
    }

    @Test
    void doitRejouerLeMessageApresLAjoutDeLaCorrespondance() throws Exception {
        // Arrange
        recevoir(RasFabrique.ras("GX-000127").medicament("GX-NOUVEAU").texte()).andExpect(status().isOk());
        correspondance(medicaments, "GX-NOUVEAU", pipTazo);
        String message = JsonPath.read(lire(administrateur, EXCEPTIONS).andReturn().getResponse().getContentAsString(),
                "$.elements[0].id");

        // Act
        ResultActions reponse = rejouer(administrateur, message);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("TRAITE"))
                .andExpect(jsonPath("$.doublon").value(false));
        administrations(administrateur, patient, "").andExpect(jsonPath("$.total").value(1));
        lire(administrateur, EXCEPTIONS).andExpect(jsonPath("$.total").value(0));
        assertThat(proprietaire().sql("SELECT count(*) FROM integration.quarantaine WHERE locataire_id = :locataire")
                .param("locataire", locataire).query(Long.class).single()).isZero();
    }

    @Test
    void doitConsignerLeRejeuAuJournalDeConfigurationDansLaTransactionDeSonEffet() throws Exception {
        // Arrange
        String message = enQuarantaine("GX-000140");
        correspondance(medicaments, "GX-NOUVEAU", pipTazo);

        // Act
        rejouer(administrateur, message).andExpect(status().isOk());

        // Assert
        List<Map<String, Object>> entrees = proprietaire().sql("SELECT objet, contenu::text AS contenu FROM "
                + "audit.entree_journal_configuration WHERE locataire_id = :locataire AND domaine = 'integration.message.rejouer'")
                .param("locataire", locataire).query().listOfRows();
        assertThat(entrees).singleElement().satisfies(entree -> {
            assertThat(entree.get("objet")).isEqualTo(message);
            assertThat(entree.get("contenu").toString()).contains("TRAITE").doesNotContain("MSH", "Tremblay");
        });
    }

    @Test
    void doitRefuserPourUnTempsAvecRetryAfterUneReceptionDontLaTraceResteVerrouillee() throws Exception {
        // Arrange
        reserverSansValider("GX-000150");

        // Act
        ResultActions reponse = recevoir(RasFabrique.ras("GX-000150").texte());

        // Assert
        reponse.andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("integration.message.reception-occupee"))
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, "2"));
        assertThat(compter("integration.message")).isZero();
        assertThat(compter("integration.quarantaine")).isZero();
    }

    /** Session concurrente fermée sans validation après chaque essai : sa trace {@code RECU} n'est jamais visible. */
    @AfterEach
    void fermerLaSessionConcurrente() throws SQLException {
        if (concurrente != null) {
            concurrente.close();
        }
    }

    /** Trace {@code RECU} insérée par une autre session et non validée : la réservation du même MSH-10 attend son issue. */
    private void reserverSansValider(String controle) throws SQLException {
        concurrente = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        concurrente.setAutoCommit(false);
        try (PreparedStatement insertion = concurrente.prepareStatement("INSERT INTO integration.message (locataire_id, id, "
                + "connecteur_id, controle, evenement, statut, recu_le) SELECT locataire_id, ?, id, ?, 'O17', 'RECU', now() "
                + "FROM integration.connecteur WHERE locataire_id = ? AND code = 'GESPHARX-HULL'")) {
            insertion.setObject(1, UUID.randomUUID());
            insertion.setString(2, controle);
            insertion.setObject(3, locataire);
            insertion.executeUpdate();
        }
    }

    @Test
    void doitAnnulerLeRejeuQuandLeJournalLeRefuse() throws Exception {
        // Arrange
        String message = enQuarantaine("GX-000141");
        correspondance(medicaments, "GX-NOUVEAU", pipTazo);
        RejouerMessageCommande commande = new RejouerMessageCommande(new LocataireId(locataire), new MessageId(UUID.fromString(message)),
                new Acteur("x".repeat(300)));

        // Act
        Throwable refus = catchThrowable(() -> rejeu.traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(RejeuNonJournalise.class).hasMessage("integration.message.rejeu-non-journalise");
        assertThat(compter("pharmacie.administration")).isZero();
        assertThat(compter("integration.quarantaine")).isEqualTo(1);
        lire(administrateur, EXCEPTIONS).andExpect(jsonPath("$.elements[0].id").value(message));
    }

    @Test
    void doitRefuserDeRejouerUnMessageDejaTraite() throws Exception {
        // Arrange
        String message = enQuarantaine("GX-000142");
        correspondance(medicaments, "GX-NOUVEAU", pipTazo);
        rejouer(administrateur, message).andExpect(status().isOk());

        // Act
        ResultActions reponse = rejouer(administrateur, message);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("integration.message.non-rejouable"));
    }

    @Test
    void doitNEnregistrerQuUneAdministrationPourDeuxReceptionsSimultaneesDuMemeMessage() throws Exception {
        // Arrange
        String contenu = RasFabrique.ras("GX-000143").texte();

        // Act
        List<Object> issues = enParallele(() -> reception.traiter(commande(contenu)), () -> reception.traiter(commande(contenu)));

        // Assert
        assertThat(issues).allSatisfy(issue -> assertThat(issue).isInstanceOf(ReceptionVue.class));
        assertThat(issues).extracting(issue -> ((ReceptionVue) issue).statut()).containsOnly("TRAITE");
        assertThat(issues).extracting(issue -> ((ReceptionVue) issue).estDoublon()).containsExactlyInAnyOrder(true, false);
        assertThat(compter("pharmacie.administration")).isEqualTo(1);
    }

    @Test
    void doitNEnregistrerQuUneAdministrationPourDeuxMessagesSimultanesDeLaMemeDose() throws Exception {
        // Arrange
        String premier = RasFabrique.ras("GX-000144").texte();
        String second = RasFabrique.ras("GX-000145").texte();

        // Act
        List<Object> issues = enParallele(() -> reception.traiter(commande(premier)), () -> reception.traiter(commande(second)));

        // Assert
        assertThat(issues).allSatisfy(issue -> assertThat(issue).isInstanceOf(ReceptionVue.class));
        assertThat(issues).extracting(issue -> ((ReceptionVue) issue).statut()).contains("TRAITE")
                .allSatisfy(statut -> assertThat(statut).isIn("TRAITE", "SANS_EFFET", "EXCEPTION"));
        assertThat(compter("pharmacie.administration")).isEqualTo(1);
    }

    @Test
    void doitDistinguerDeuxSitesAuxNumerosDOrdreQuiSeRecouvrent() throws Exception {
        // Arrange
        recevoir(RasFabrique.ras("GX-000146").texte()).andExpect(jsonPath("$.statut").value("TRAITE"));

        // Act
        ResultActions reponse = mvc.perform(post("/api/v1/integration/connecteurs/GESPHARX-SEPTILES/messages")
                .header(HttpHeaders.AUTHORIZATION, moteur).contentType(MediaType.TEXT_PLAIN)
                .content(RasFabrique.ras("GX-000146").texte()));

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("TRAITE")).andExpect(jsonPath("$.doublon").value(false));
        administrations(administrateur, patient, "").andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void doitRefuserDeRessusciterUneAdministrationAnnulee() throws Exception {
        // Arrange
        recevoir(RasFabrique.ras("GX-000147").texte()).andExpect(status().isOk());
        recevoir(RasFabrique.ras("GX-000148").action("D").texte()).andExpect(status().isOk());

        // Act
        ResultActions reponse = recevoir(RasFabrique.ras("GX-000149").texte());

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("EXCEPTION"))
                .andExpect(jsonPath("$.motif").value("pharmacie.administration.deja-annulee"));
    }

    @Test
    void doitMettreEnQuarantaineNonRejouableUnRasSansSegmentObligatoire() throws Exception {
        // Arrange
        String sansVoie = RasFabrique.ras("GX-000150").texte().replace("\rRXR|IV", "");

        // Act
        ResultActions reponse = recevoir(sansVoie);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("EXCEPTION"))
                .andExpect(jsonPath("$.motif").value("integration.message.segment-obligatoire-absent"));
        lire(administrateur, EXCEPTIONS).andExpect(jsonPath("$.elements[0].estRejouable").value(false));
        assertThat(compter("integration.quarantaine")).isZero();
    }

    @Test
    void doitGarderEnQuarantaineUnRejeuEncoreRefuse() throws Exception {
        // Arrange
        recevoir(RasFabrique.ras("GX-000128").medicament("GX-NOUVEAU").texte()).andExpect(status().isOk());
        String message = JsonPath.read(lire(administrateur, EXCEPTIONS).andReturn().getResponse().getContentAsString(),
                "$.elements[0].id");

        // Act
        ResultActions reponse = rejouer(administrateur, message);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("EXCEPTION"))
                .andExpect(jsonPath("$.motif").value("pharmacie.administration.medicament-sans-correspondance"));
        lire(administrateur, EXCEPTIONS).andExpect(jsonPath("$.elements[0].estRejouable").value(true));
    }

    @Test
    void doitAjouterLAnnulationSansEffacerLAdministration() throws Exception {
        // Arrange
        recevoir(RasFabrique.ras("GX-000129").texte()).andExpect(status().isOk());
        recevoir(RasFabrique.ras("GX-000130").action("D").texte()).andExpect(jsonPath("$.statut").value("TRAITE"));

        // Act
        ResultActions reponse = administrations(administrateur, patient, "");

        // Assert
        reponse.andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].etat").value("ANNULEE"));
        assertThat(proprietaire().sql("SELECT count(*) FROM pharmacie.administration WHERE locataire_id = :locataire")
                .param("locataire", locataire).query(Long.class).single()).isEqualTo(2);
    }

    @Test
    void doitMettreEnQuarantaineUnUsagerInconnuSansLInscrire() throws Exception {
        // Act
        ResultActions reponse = recevoir(RasFabrique.ras("GX-000131").identifiants("INCO12345678^^^RAMQ^JHN").texte());

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("EXCEPTION"))
                .andExpect(jsonPath("$.motif").value("integration.patient.non-rapproche"));
        assertThat(proprietaire().sql("SELECT count(*) FROM patient.patient WHERE locataire_id = :locataire")
                .param("locataire", locataire).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void doitAccepterUneOrdonnanceSansEffet() throws Exception {
        // Arrange
        String rde = "MSH|^~\\&|GESPHARX|PHARM|VinaMedic|SQO|20261127101500||RDE^O11^RDE_O11|GX-000132|P|2.5.1\r"
                + "PID|1||TREJ85041299^^^RAMQ^JHN||Tremblay^Jeanne";

        // Act
        ResultActions reponse = recevoir(rde);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("SANS_EFFET"));
    }

    @Test
    void doitNommerLeChampDUnePeriodeInvalide() throws Exception {
        // Arrange
        recevoir(RasFabrique.ras("GX-000133").texte()).andExpect(status().isOk());

        // Act
        ResultActions reponse = administrations(administrateur, patient, "?du=2026-11-28&au=2026-11-01");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("au"))
                .andExpect(jsonPath("$.erreurs[0].code").value("pharmacie.administration.periode-invalide"));
    }

    @Test
    void doitExclureLesJoursHorsDeLaPeriode() throws Exception {
        // Arrange
        recevoir(RasFabrique.ras("GX-000151").texte()).andExpect(status().isOk());

        // Act
        ResultActions reponse = administrations(administrateur, patient, "?du=2026-11-28");

        // Assert
        reponse.andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitInclureLesBornesDeLaPeriode() throws Exception {
        // Arrange
        recevoir(RasFabrique.ras("GX-000152").texte()).andExpect(status().isOk());

        // Act
        ResultActions reponse = administrations(administrateur, patient, "?du=2026-11-27&au=2026-11-27");

        // Assert
        reponse.andExpect(jsonPath("$.elements", hasSize(1)));
    }

    @Test
    void doitReserverLaLectureALaPermissionDesAdministrations() throws Exception {
        // Act
        ResultActions reponse = administrations(lecteurIntegration, patient, "");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitTenirPourIntrouvableLUsagerDUnAutreTenant() throws Exception {
        // Arrange
        String voisin = Jetons.porteur(UUID.randomUUID(), "pharmacie.administration.lire");

        // Act
        ResultActions reponse = administrations(voisin, patient, "");

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("pharmacie.patient.introuvable"));
    }

    @Test
    void doitReserverLeRejeuAuxAdministrateursDesInterfaces() throws Exception {
        // Act
        ResultActions reponse = rejouer(lecteurIntegration, UUID.randomUUID().toString());

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitTenirPourIntrouvableLeMessageDUnAutreTenant() throws Exception {
        // Arrange
        recevoir(RasFabrique.ras("GX-000134").medicament("GX-NOUVEAU").texte()).andExpect(status().isOk());
        String message = JsonPath.read(lire(administrateur, EXCEPTIONS).andReturn().getResponse().getContentAsString(),
                "$.elements[0].id");
        String voisin = Jetons.porteur(UUID.randomUUID(), "integration.administrer");

        // Act
        ResultActions reponse = rejouer(voisin, message);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("integration.message.introuvable"));
    }

    private String enQuarantaine(String controle) throws Exception {
        recevoir(RasFabrique.ras(controle).medicament("GX-NOUVEAU").texte()).andExpect(jsonPath("$.statut").value("EXCEPTION"));
        return JsonPath.read(lire(administrateur, EXCEPTIONS).andReturn().getResponse().getContentAsString(), "$.elements[0].id");
    }

    private RecevoirMessageCommande commande(String contenu) {
        return new RecevoirMessageCommande(new LocataireId(locataire), "GESPHARX-HULL", contenu);
    }

    private long compter(String table) {
        return proprietaire().sql("SELECT count(*) FROM " + table + " WHERE locataire_id = :locataire").param("locataire", locataire)
                .query(Long.class).single();
    }

    /** Lance les deux réceptions au même instant (barrière) et rend leur issue, ou l'exception levée. */
    private static List<Object> enParallele(Callable<Object> premiere, Callable<Object> seconde) throws Exception {
        CyclicBarrier depart = new CyclicBarrier(2);
        try (ExecutorService fils = Executors.newFixedThreadPool(2)) {
            List<Future<Object>> issues = List.of(premiere, seconde).stream().map(tache -> fils.submit(() -> {
                depart.await();
                try {
                    return tache.call();
                } catch (RuntimeException erreur) {
                    return erreur;
                }
            })).toList();
            List<Object> resultats = new ArrayList<>();
            for (Future<Object> issue : issues) {
                resultats.add(issue.get(60, TimeUnit.SECONDS));
            }
            return resultats;
        }
    }

    private String catalogue(String code) throws Exception {
        return idCree(envoyer(CATALOGUES, "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}}"));
    }

    private String valeur(String catalogue, String code) throws Exception {
        return idCree(envoyer(CATALOGUES + "/" + catalogue + "/valeurs", "{\"code\": \"" + code + "\", \"libelles\": "
                + "{\"fr-CA\": \"" + code + "\"}, \"ordre\": 1, \"effetDu\": \"2020-01-01\"}"));
    }

    private void correspondance(String catalogue, String code, String valeur) throws Exception {
        idCree(envoyer(CATALOGUES + "/" + catalogue + "/correspondances", "{\"systemeSource\": \"GESPHARX\", \"codeSource\": \""
                + code + "\", \"valeurId\": \"" + valeur + "\", \"effetDu\": \"2020-01-01\"}"));
    }

    private ResultActions recevoir(String contenu) throws Exception {
        return mvc.perform(post(RECEPTION).header(HttpHeaders.AUTHORIZATION, moteur).contentType(MediaType.TEXT_PLAIN)
                .content(contenu));
    }

    private ResultActions rejouer(String jeton, String message) throws Exception {
        return mvc.perform(post(EXCEPTIONS + "/" + message + "/rejeu").header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions administrations(String jeton, String usager, String filtres) throws Exception {
        return lire(jeton, "/api/v1/patients/" + usager + "/administrations" + filtres);
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(String chemin, String corps) throws Exception {
        MockHttpServletRequestBuilder requete = post(chemin).header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content(corps);
        return mvc.perform(requete);
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
