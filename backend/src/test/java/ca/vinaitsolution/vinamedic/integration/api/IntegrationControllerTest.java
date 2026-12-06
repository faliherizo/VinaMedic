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

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** ST-01 de bout en bout sur PostgreSQL réel (Spring Data JPA / Hibernate) : critères CA-1 à CA-8 et CA-T de la fiche. */
class IntegrationControllerTest extends IntegrationPostgres {

    private static final String CONNECTEURS = "/api/v1/integration/connecteurs";
    private static final String RECEPTION = CONNECTEURS + "/CLINIBASE-HULL/messages";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "integration.lire", "integration.administrer",
            "referentiel.administrer", "organisation.lire", "organisation.administrer", "patient.lire", "patient.creer",
            "parcours.lire");
    private final String moteur = Jetons.porteur(locataire, "integration.recevoir");
    private String installation;
    private String urgence;
    private String medecine;

    @BeforeEach
    void configurerLeTenant() throws Exception {
        installation = configurer(administrateur);
        urgence = uniteDe(installation, "URG");
        medecine = idCree(envoyer("/api/v1/installations/" + installation + "/unites", "{\"code\": \"MED\", \"nom\": \"Médecine\"}"));
    }

    /** Types d'identifiant, installation, unité URG et connecteur CLINIBASE-HULL du tenant de ce jeton ; rend l'installation. */
    private String configurer(String jeton) throws Exception {
        type(jeton, "{\"code\": \"DOSSIER\", \"libelles\": {\"fr-CA\": \"Dossier\"}, \"portee\": \"INSTALLATION\", "
                + "\"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", \"caracteresVisibles\": 2, "
                + "\"estUnique\": true, \"exigeMotifDemasquage\": false}");
        type(jeton, "{\"code\": \"NAM\", \"libelles\": {\"fr-CA\": \"NAM\"}, \"portee\": \"LOCATAIRE\", "
                + "\"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", \"caracteresVisibles\": 4, "
                + "\"estUnique\": false, \"exigeMotifDemasquage\": false}");
        String installationId = idCree(envoyer(jeton, "/api/v1/installations",
                "{\"code\": \"HULL\", \"nom\": \"Hôpital de Hull\", \"activeDu\": \"2020-01-01\"}"));
        idCree(envoyer(jeton, "/api/v1/installations/" + installationId + "/unites", "{\"code\": \"URG\", \"nom\": \"Urgence\"}"));
        idCree(connecteur(jeton, "CLINIBASE-HULL", installationId));
        return installationId;
    }

    @Test
    void doitAdmettreUnNouveauPatientALaReceptionDUnA01() throws Exception {
        // Arrange
        recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur).andExpect(status().isOk());

        // Act
        ResultActions reponse = sejours(patientParDossier("H-123"));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].numeroVisite").value("V-1001"))
                .andExpect(jsonPath("$[0].admisLe").value("2026-11-02T08:30:00"))
                .andExpect(jsonPath("$[0].mouvements[0].uniteId").value(urgence))
                .andExpect(jsonPath("$[0].mouvements[0].nature").value("ADMISSION"));
    }

    @Test
    void doitAccuserReceptionDuTraitement() throws Exception {
        // Act
        ResultActions reponse = recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("TRAITE"))
                .andExpect(jsonPath("$.doublon").value(false));
    }

    @Test
    void doitSuivreLeTransfertPuisLaSortie() throws Exception {
        // Arrange
        recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur);
        recevoir(String.join("\r", Hl7Fabrique.adt("A02", "MSG-0002").entete(), "EVN|A02|202611031000",
                "PID|1||H-123^^^HULL^MR", Hl7Fabrique.adt("A02", "MSG-0002").unite("MED").pv1("", "")), moteur);
        recevoir(String.join("\r", Hl7Fabrique.adt("A03", "MSG-0003").entete(), "PID|1||H-123^^^HULL^MR",
                Hl7Fabrique.adt("A03", "MSG-0003").pv1("", "202611051130")), moteur);

        // Act
        ResultActions reponse = sejours(patientParDossier("H-123"));

        // Assert
        reponse.andExpect(jsonPath("$[0].mouvements", hasSize(3)))
                .andExpect(jsonPath("$[0].mouvements[1].uniteId").value(medecine))
                .andExpect(jsonPath("$[0].mouvements[1].debut").value("2026-11-03T10:00:00"))
                .andExpect(jsonPath("$[0].mouvements[2].nature").value("SORTIE"))
                .andExpect(jsonPath("$[0].mouvements[2].uniteId").value(medecine))
                .andExpect(jsonPath("$[0].sortiLe").value("2026-11-05T11:30:00"))
                .andExpect(jsonPath("$[0].uniteCouranteId").doesNotExist());
    }

    @Test
    void doitAnnulerLeTransfertParUnA12SansLEffacer() throws Exception {
        // Arrange
        recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur);
        recevoir(Hl7Fabrique.adt("A02", "MSG-0002").unite("MED").texte("202611031000"), moteur);
        recevoir(Hl7Fabrique.adt("A12", "MSG-0003").texte("202611031100"), moteur).andExpect(jsonPath("$.statut").value("TRAITE"));

        // Act
        ResultActions reponse = sejours(patientParDossier("H-123"));

        // Assert
        reponse.andExpect(jsonPath("$[0].mouvements", hasSize(2)))
                .andExpect(jsonPath("$[0].mouvements[1].nature").value("TRANSFERT"))
                .andExpect(jsonPath("$[0].mouvements[1].annuleLe").value("2026-11-03T11:00:00"))
                .andExpect(jsonPath("$[0].uniteCouranteId").value(urgence));
    }

    @Test
    void doitRouvrirLeSejourParUnA13() throws Exception {
        // Arrange
        recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur);
        recevoir(Hl7Fabrique.adt("A03", "MSG-0002").texte("202611051130"), moteur);
        recevoir(Hl7Fabrique.adt("A13", "MSG-0003").texte("202611051200"), moteur);

        // Act
        ResultActions reponse = sejours(patientParDossier("H-123"));

        // Assert
        reponse.andExpect(jsonPath("$[0].sortiLe").doesNotExist())
                .andExpect(jsonPath("$[0].uniteCouranteId").value(urgence))
                .andExpect(jsonPath("$[0].mouvements[1].nature").value("SORTIE"))
                .andExpect(jsonPath("$[0].mouvements[1].annuleLe").value("2026-11-05T12:00:00"));
    }

    /** VM-20 (EF-22) : l'A11 annule le séjour entier sans l'effacer ; il ne reçoit plus d'événement. */
    @Test
    void doitAnnulerLeSejourParUnA11PuisRefuserToutEvenementUlterieur() throws Exception {
        // Arrange
        recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur);
        recevoir(Hl7Fabrique.adt("A11", "MSG-0002").texte("202611021000"), moteur);

        // Act
        ResultActions sortie = recevoir(Hl7Fabrique.adt("A03", "MSG-0003").texte("202611051130"), moteur);

        // Assert
        sortie.andExpect(jsonPath("$.statut").value("EXCEPTION")).andExpect(jsonPath("$.motif").value("parcours.sejour.annule"));
        sejours(patientParDossier("H-123")).andExpect(jsonPath("$[0].mouvements", hasSize(1)))
                .andExpect(jsonPath("$[0].mouvements[0].annuleLe").value("2026-11-02T10:00:00"))
                .andExpect(jsonPath("$[0].uniteCouranteId").doesNotExist())
                .andExpect(jsonPath("$[0].sortiLe").doesNotExist());
    }

    /** VM-20 (EF-22) : l'inscription à l'urgence (A04 de Med-Urge ou Stat-Urgence) ouvre un séjour dans l'unité transmise. */
    @Test
    void doitOuvrirUnSejourParUnA04() throws Exception {
        // Act
        ResultActions reponse = recevoir(Hl7Fabrique.adt("A04", "MSG-0001").texte(), moteur);

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("TRAITE"));
        sejours(patientParDossier("H-123")).andExpect(jsonPath("$[0].uniteCouranteId").value(urgence))
                .andExpect(jsonPath("$[0].mouvements[0].nature").value("ADMISSION"));
    }

    @Test
    void doitMettreEnExceptionUneAnnulationSansTransfert() throws Exception {
        // Arrange
        recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur);

        // Act
        ResultActions reponse = recevoir(Hl7Fabrique.adt("A12", "MSG-0002").texte(), moteur);

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("EXCEPTION"))
                .andExpect(jsonPath("$.motif").value("parcours.annulation-impossible"));
    }

    @Test
    void doitNeMontrerQueLesSejoursDeLInstallationDeLaPortee() throws Exception {
        // Arrange
        String gatineau = idCree(envoyer("/api/v1/installations",
                "{\"code\": \"GAT\", \"nom\": \"Hôpital de Gatineau\", \"activeDu\": \"2020-01-01\"}"));
        idCree(envoyer("/api/v1/installations/" + gatineau + "/unites", "{\"code\": \"URG\", \"nom\": \"Urgence\"}"));
        idCree(connecteur("CLINIBASE-GAT", gatineau));
        recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur);
        mvc.perform(post(CONNECTEURS + "/CLINIBASE-GAT/messages").header(HttpHeaders.AUTHORIZATION, moteur)
                .contentType(MediaType.TEXT_PLAIN).content(Hl7Fabrique.adt("A01", "MSG-0002").texte()))
                .andExpect(jsonPath("$.statut").value("TRAITE"));
        String patient = patientParDossier("H-123");
        sejours(patient).andExpect(jsonPath("$", hasSize(2)));

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/patients/" + patient + "/sejours")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteurLimite(locataire, UUID.fromString(gatineau), "parcours.lire")));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].installationId").value(gatineau));
    }

    @Test
    void doitAcquitterUnDoublonSansCreerDeSecondSejour() throws Exception {
        // Arrange
        recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur);

        // Act
        ResultActions reponse = recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.doublon").value(true));
        sejours(patientParDossier("H-123")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void doitMettreEnExceptionUneUniteInconnueSansCreerDePatient() throws Exception {
        // Act
        ResultActions reponse = recevoir(Hl7Fabrique.adt("A01", "MSG-0001").unite("ICU").texte(), moteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("EXCEPTION"))
                .andExpect(jsonPath("$.motif").value("integration.unite-inconnue"));
        assertThat(patientsParDossier("H-123")).isEmpty();
        lire("/api/v1/integration/exceptions?taille=10").andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].controle").value("MSG-0001"))
                .andExpect(jsonPath("$.elements[0].evenement").value("A01"))
                .andExpect(jsonPath("$.elements[0].motif").value("integration.unite-inconnue"));
    }

    @Test
    void doitAnnulerToutLeTraitementQuandLeSejourEstRefuse() throws Exception {
        // Arrange
        recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur);
        String autrePatient = Hl7Fabrique.adt("A01", "MSG-0002").identifiants("H-999^^^HULL^MR").texte();

        // Act
        ResultActions reponse = recevoir(autrePatient, moteur);

        // Assert
        reponse.andExpect(jsonPath("$.motif").value("parcours.sejour.deja-existant"));
        assertThat(patientsParDossier("H-999")).isEmpty();
    }

    @Test
    void doitRetraiterUnMessageEnExceptionUneFoisLaConfigurationCorrigee() throws Exception {
        // Arrange
        recevoir(Hl7Fabrique.adt("A01", "MSG-0001").unite("ICU").texte(), moteur);
        envoyer("/api/v1/installations/" + installation + "/unites", "{\"code\": \"ICU\", \"nom\": \"Soins intensifs\"}");

        // Act
        ResultActions reponse = recevoir(Hl7Fabrique.adt("A01", "MSG-0001").unite("ICU").texte(), moteur);

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("TRAITE")).andExpect(jsonPath("$.doublon").value(false));
        lire("/api/v1/integration/exceptions").andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitMettreEnExceptionUneIdentiteAmbigue() throws Exception {
        // Arrange
        patient("Tremblay");
        patient("Gagnon");
        String parNamSeulement = Hl7Fabrique.adt("A01", "MSG-0001").identifiants("TREJ85041299^^^RAMQ^JHN").texte();

        // Act
        ResultActions reponse = recevoir(parNamSeulement, moteur);

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("EXCEPTION"))
                .andExpect(jsonPath("$.motif").value("patient.identite.ambigue"));
    }

    @Test
    void doitRefuserUnMessageIllisible() throws Exception {
        // Act
        ResultActions reponse = recevoir("MSH|^~\\&|CLINIBASE", moteur);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("integration.message.illisible"));
    }

    @Test
    void doitRefuserUnConnecteurDesactivePuisAccepterApresReactivation() throws Exception {
        // Arrange
        String id = JsonPath.read(lire(CONNECTEURS).andReturn().getResponse().getContentAsString(), "$[0].id");
        envoyer(CONNECTEURS + "/" + id + "/desactivation", "");
        recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("integration.connecteur.desactive"));
        envoyer(CONNECTEURS + "/" + id + "/reactivation", "");

        // Act
        ResultActions reponse = recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur);

        // Assert
        reponse.andExpect(status().isOk());
    }

    @Test
    void doitTraiterLeMessageDUnAutreTenantSansToucherAuxDonneesDuPremier() throws Exception {
        // Arrange
        UUID voisin = UUID.randomUUID();
        String administrateurVoisin = Jetons.porteur(voisin, "integration.lire", "integration.administrer",
                "referentiel.administrer", "organisation.administrer", "patient.lire", "parcours.lire");
        configurer(administrateurVoisin);
        recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), moteur);

        // Act
        ResultActions reponse = recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(),
                Jetons.porteur(voisin, "integration.recevoir"));

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("TRAITE")).andExpect(jsonPath("$.doublon").value(false));
        assertThat(patientsParDossier(administrateurVoisin, "H-123")).hasSize(1)
                .doesNotContainAnyElementsOf(patientsParDossier("H-123"));
        sejours(patientParDossier("H-123")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void doitIgnorerLeConnecteurDUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(),
                Jetons.porteur(UUID.randomUUID(), "integration.recevoir"));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("integration.connecteur.introuvable"));
    }

    @Test
    void doitReserverLaReceptionAuCompteDuMoteurDInterface() throws Exception {
        // Act
        ResultActions reponse = recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte(), administrateur);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitInterdireAuMoteurDeConfigurerLesConnecteurs() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(CONNECTEURS).header(HttpHeaders.AUTHORIZATION, moteur));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitListerLeConnecteurCree() throws Exception {
        // Act
        ResultActions reponse = lire(CONNECTEURS);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code").value("CLINIBASE-HULL"))
                .andExpect(jsonPath("$[0].installationId").value(installation))
                .andExpect(jsonPath("$[0].typeDossier").value("DOSSIER"))
                .andExpect(jsonPath("$[0].typeProvincial").value("NAM"))
                .andExpect(jsonPath("$[0].actif").value(true));
    }

    @Test
    void doitIndiquerLEmplacementDuConnecteurCree() throws Exception {
        // Act
        ResultActions reponse = connecteur("CLINIBASE-GATINEAU", installation);

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION,
                CONNECTEURS + "/" + JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id")));
    }

    @Test
    void doitRefuserUnCodeDeConnecteurDejaUtilise() throws Exception {
        // Act
        ResultActions reponse = connecteur("CLINIBASE-HULL", installation);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("integration.connecteur.code-deja-utilise"));
    }

    @Test
    void doitRefuserUneInstallationDUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = connecteur("CLINIBASE-GATINEAU", UUID.randomUUID().toString());

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].code", hasItem("integration.connecteur.installation-inconnue")));
    }

    @Test
    void doitRefuserUnTypeDIdentifiantInconnuDuTenant() throws Exception {
        // Act
        ResultActions reponse = envoyer(CONNECTEURS, "{\"code\": \"CLINIBASE-GATINEAU\", \"nom\": \"Clinibase\", "
                + "\"systemeSource\": \"CLINIBASE\", \"installationId\": \"" + installation + "\", \"typeDossier\": \"MRN\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("typeDossier"))
                .andExpect(jsonPath("$.erreurs[0].code").value("integration.connecteur.type-inconnu"));
    }

    @Test
    void doitRefuserDeReactiverUnConnecteurInconnu() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post(CONNECTEURS + "/" + UUID.randomUUID() + "/reactivation")
                .header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    private ResultActions recevoir(String contenu, String jeton) throws Exception {
        return mvc.perform(post(RECEPTION).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.TEXT_PLAIN)
                .content(contenu));
    }

    private ResultActions connecteur(String code, String installationId) throws Exception {
        return connecteur(administrateur, code, installationId);
    }

    private ResultActions connecteur(String jeton, String code, String installationId) throws Exception {
        return envoyer(jeton, CONNECTEURS, "{\"code\": \"" + code + "\", \"nom\": \"Clinibase\", \"systemeSource\": \"CLINIBASE\", "
                + "\"installationId\": \"" + installationId + "\", \"typeDossier\": \"DOSSIER\", \"typeProvincial\": \"NAM\"}");
    }

    private void patient(String nom) throws Exception {
        idCree(envoyer("/api/v1/patients", "{\"nom\": \"" + nom + "\", \"prenom\": \"Jeanne\", \"dateNaissance\": "
                + "\"1985-04-12\", \"identifiants\": [{\"codeType\": \"NAM\", \"valeur\": \"TREJ85041299\"}]}"));
    }

    private String patientParDossier(String valeur) throws Exception {
        return patientsParDossier(valeur).getFirst();
    }

    private List<String> patientsParDossier(String valeur) throws Exception {
        return patientsParDossier(administrateur, valeur);
    }

    private List<String> patientsParDossier(String jeton, String valeur) throws Exception {
        String page = envoyer(jeton, "/api/v1/patients/recherches", "{\"identifiant\": {\"codeType\": \"DOSSIER\", \"valeur\": \""
                + valeur + "\"}}").andReturn().getResponse().getContentAsString();
        return JsonPath.read(page, "$.elements[*].id");
    }

    private ResultActions sejours(String patient) throws Exception {
        return lire("/api/v1/patients/" + patient + "/sejours");
    }

    private ResultActions lire(String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, administrateur));
    }

    private ResultActions envoyer(String chemin, String corps) throws Exception {
        return envoyer(administrateur, chemin, corps);
    }

    private ResultActions envoyer(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private void type(String jeton, String corps) throws Exception {
        idCree(envoyer(jeton, "/api/v1/referentiels/types-identifiant", corps));
    }

    private String uniteDe(String installationId, String code) throws Exception {
        String unites = lire("/api/v1/installations/" + installationId + "/unites").andReturn().getResponse()
                .getContentAsString();
        return JsonPath.<List<String>>read(unites, "$[?(@.code == '" + code + "')].id").getFirst();
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
