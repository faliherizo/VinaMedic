package ca.vinaitsolution.vinamedic.laboratoire.api;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import ca.vinaitsolution.vinamedic.integration.doublure.OruFabrique;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.CulturePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.PeriodeResultatsVue;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** ST-01 bis de bout en bout sur PostgreSQL réel (Spring Data JPA / Hibernate) : critères CA-1 à CA-8 de la fiche. */
class LaboratoireControllerTest extends IntegrationPostgres {

    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String PARAMETRES = "/api/v1/laboratoire/parametres";
    private static final String RECEPTION = "/api/v1/integration/connecteurs/SIL-HULL/messages";
    private static final PeriodeResultatsVue NOVEMBRE = new PeriodeResultatsVue(LocalDateTime.parse("2026-11-01T00:00"),
            LocalDateTime.parse("2026-12-01T00:00"), Instant.parse("2026-11-01T00:00:00Z"), Instant.parse("2026-12-01T00:00:00Z"));
    private final UUID locataire = UUID.randomUUID();
    private final UUID autreLocataire = UUID.randomUUID();
    private final String administrateur = administrateur(locataire);
    private final String autreAdministrateur = administrateur(autreLocataire);
    private final String moteur = Jetons.porteur(locataire, "integration.recevoir");
    private final String autreMoteur = Jetons.porteur(autreLocataire, "integration.recevoir");
    private Tenant tenant;

    @Autowired
    private ResultatsPatient resultatsPatient;

    /** Catalogues et valeurs créés pour un tenant. */
    private record Tenant(String specimens, String organismes, String hemoculture, String sarm) {
    }

    @BeforeEach
    void configurerLeTenant() throws Exception {
        tenant = configurer(administrateur);
        designer(administrateur, tenant).andExpect(status().isNoContent());
    }

    @Test
    void doitCreerLeResultatTraduitDansLesValeursDuTenant() throws Exception {
        // Arrange
        recevoir(moteur, OruFabrique.oru("ORU-1").groupes(OruFabrique.groupe("L-1", "P", "BC", "MRSA")).texte())
                .andExpect(jsonPath("$.statut").value("TRAITE"));

        // Act
        ResultActions reponse = resultats(administrateur, patientParDossier(administrateur));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].systemeSource").value("SIL-P"))
                .andExpect(jsonPath("$.elements[0].identifiantSource").value("L-1"))
                .andExpect(jsonPath("$.elements[0].versions[0].numero").value(1))
                .andExpect(jsonPath("$.elements[0].versions[0].statut").value("PRELIMINAIRE"))
                .andExpect(jsonPath("$.elements[0].versions[0].typeSpecimenId").value(tenant.hemoculture()))
                .andExpect(jsonPath("$.elements[0].versions[0].organismeIds[0]").value(tenant.sarm()))
                .andExpect(jsonPath("$.elements[0].versions[0].preleveLe").value("2026-11-02T07:00:00"));
    }

    @Test
    void doitConserverLaVersionPrecedenteApresUneCorrection() throws Exception {
        // Arrange
        recevoir(moteur, OruFabrique.oru("ORU-1").groupes(OruFabrique.groupe("L-1", "P", "BC", "MRSA")).texte());
        recevoir(moteur, OruFabrique.oru("ORU-2").groupes(OruFabrique.groupe("L-1", "C", "BC")).texte());

        // Act
        ResultActions doublon = recevoir(moteur, OruFabrique.oru("ORU-2").groupes(OruFabrique.groupe("L-1", "C", "BC")).texte());

        // Assert
        doublon.andExpect(jsonPath("$.doublon").value(true));
        resultats(administrateur, patientParDossier(administrateur)).andExpect(jsonPath("$.elements[0].versions", hasSize(2)))
                .andExpect(jsonPath("$.elements[0].versions[0].statut").value("PRELIMINAIRE"))
                .andExpect(jsonPath("$.elements[0].versions[1].statut").value("CORRIGE"))
                .andExpect(jsonPath("$.elements[0].versions[1].organismeIds", hasSize(0)));
    }

    @Test
    void doitAnnulerToutLeMessageQuandUnOrganismeNAPasDeCorrespondance() throws Exception {
        // Act
        ResultActions reponse = recevoir(moteur, OruFabrique.oru("ORU-1").groupes(OruFabrique.groupe("L-1", "F", "BC", "XYZ"))
                .texte());

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("EXCEPTION"))
                .andExpect(jsonPath("$.motif").value("laboratoire.correspondance.organisme-absente"));
        assertThat(patientsParDossier(administrateur)).isEmpty();
        lire(administrateur, "/api/v1/integration/exceptions").andExpect(jsonPath("$.elements[0].evenement").value("R01"));
    }

    @Test
    void doitExigerUneCorrectionApresUnResultatFinal() throws Exception {
        // Arrange
        recevoir(moteur, OruFabrique.oru("ORU-1").texte());

        // Act
        ResultActions reponse = recevoir(moteur, OruFabrique.oru("ORU-2").groupes(OruFabrique.groupe("L-1", "P", "BC")).texte());

        // Assert
        reponse.andExpect(jsonPath("$.motif").value("laboratoire.resultat.correction-attendue"));
    }

    @Test
    void doitRattacherLeResultatAuSejourDuPatient() throws Exception {
        // Arrange
        recevoir(moteur, Hl7Fabrique.adt("A01", "ADT-1").texte()).andExpect(jsonPath("$.statut").value("TRAITE"));
        recevoir(moteur, OruFabrique.oru("ORU-1").visite("V-1001").texte());
        String patient = patientParDossier(administrateur);
        String sejour = JsonPath.read(lire(administrateur, "/api/v1/patients/" + patient + "/sejours").andReturn()
                .getResponse().getContentAsString(), "$[0].id");

        // Act
        ResultActions reponse = resultats(administrateur, patient);

        // Assert
        reponse.andExpect(jsonPath("$.elements[0].versions[0].sejourId").value(sejour));
    }

    @Test
    void doitRefuserLeSejourDUnAutrePatient() throws Exception {
        // Arrange
        recevoir(moteur, Hl7Fabrique.adt("A01", "ADT-1").identifiants("H-999^^^HULL^MR").texte());

        // Act
        ResultActions reponse = recevoir(moteur, OruFabrique.oru("ORU-1").visite("V-1001").texte());

        // Assert
        reponse.andExpect(jsonPath("$.motif").value("integration.sejour.autre-patient"));
    }

    @Test
    void doitRefuserUnSejourInconnu() throws Exception {
        // Act
        ResultActions reponse = recevoir(moteur, OruFabrique.oru("ORU-1").visite("V-404").texte());

        // Assert
        reponse.andExpect(jsonPath("$.motif").value("integration.sejour.inconnu"));
    }

    @Test
    void doitLireLesParametresDesignes() throws Exception {
        // Act
        ResultActions reponse = lire(administrateur, PARAMETRES);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.catalogueSpecimensId").value(tenant.specimens()))
                .andExpect(jsonPath("$.catalogueOrganismesId").value(tenant.organismes()))
                .andExpect(jsonPath("$.codesObservationOrganisme[0]").value(OruFabrique.OBSERVATION_ORGANISME))
                .andExpect(jsonPath("$.catalogues", hasSize(2)));
    }

    @Test
    void doitRetirerLesDesignations() throws Exception {
        // Arrange
        envoyer(administrateur, PARAMETRES, "{}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = lire(administrateur, PARAMETRES);

        // Assert
        reponse.andExpect(jsonPath("$.catalogueSpecimensId").doesNotExist())
                .andExpect(jsonPath("$.codesObservationOrganisme", hasSize(0)));
    }

    @Test
    void doitRefuserLeCatalogueDUnAutreTenant() throws Exception {
        // Arrange
        Tenant autre = configurer(autreAdministrateur);

        // Act
        ResultActions reponse = designer(administrateur, autre);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("catalogueSpecimensId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("laboratoire.parametres.catalogue-inconnu"));
    }

    @Test
    void doitRefuserDesCodesDObservationEnDouble() throws Exception {
        // Act
        ResultActions reponse = envoyer(administrateur, PARAMETRES, "{\"codesObservationOrganisme\": [\"ORG\", \"ORG\"]}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("laboratoire.parametres.codes-invalides"));
    }

    @Test
    void doitIsolerLesResultatsDeChaqueTenant() throws Exception {
        // Arrange
        Tenant autre = configurer(autreAdministrateur);
        designer(autreAdministrateur, autre);
        recevoir(moteur, OruFabrique.oru("ORU-1").texte());
        recevoir(autreMoteur, OruFabrique.oru("ORU-1").texte()).andExpect(jsonPath("$.statut").value("TRAITE"));
        String patient = patientParDossier(administrateur);

        // Act
        ResultActions reponse = resultats(autreAdministrateur, patient);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("laboratoire.patient-introuvable"));
        resultats(administrateur, patient).andExpect(jsonPath("$.total").value(1));
        resultats(autreAdministrateur, patientParDossier(autreAdministrateur)).andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void doitMettreEnExceptionUnTenantSansDesignation() throws Exception {
        // Arrange
        configurer(autreAdministrateur);

        // Act
        ResultActions reponse = recevoir(autreMoteur, OruFabrique.oru("ORU-1").texte());

        // Assert
        reponse.andExpect(jsonPath("$.motif").value("laboratoire.parametres.incomplets"));
    }

    @Test
    void doitReserverLaLectureDesResultatsALaPermissionDuLaboratoire() throws Exception {
        // Act
        ResultActions reponse = resultats(Jetons.porteur(locataire, "patient.lire", "laboratoire.administrer"),
                UUID.randomUUID().toString());

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitReserverLaDesignationALAdministrateurDuLaboratoire() throws Exception {
        // Act
        ResultActions reponse = envoyer(Jetons.porteur(locataire, "laboratoire.lire"), PARAMETRES, "{}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRetenirLaMesureDUneAnalyseSuivieRecueParOruAvecSaValeurEtSonUnite() throws Exception {
        // Arrange
        String crp = designerAvecValeur("laboratoire.analyses-suivies", "analyse-suivie", "CRP", "1988-5");
        String biochimie = groupeAnalyse("B-1", "1988-5^CRP^LN", "OBX|1|NM|1988-5^CRP^LN||12.5|mg/L|||||F");

        // Act
        recevoir(moteur, OruFabrique.oru("ORU-M1").groupes(biochimie).texte()).andExpect(jsonPath("$.statut").value("TRAITE"));

        // Assert
        String mesures = proprietaire().sql("SELECT v.mesures::text FROM laboratoire.version_resultat v JOIN laboratoire.resultat r "
                + "ON r.locataire_id = v.locataire_id AND r.id = v.resultat_id WHERE r.locataire_id = ? AND r.identifiant_source = 'B-1'")
                .param(locataire).query(String.class).single();
        assertThat(JsonPath.<String>read(mesures, "$[0].analyse")).isEqualTo(crp);
        assertThat(JsonPath.<String>read(mesures, "$[0].valeur")).isEqualTo("12.5");
        assertThat(JsonPath.<String>read(mesures, "$[0].unite")).isEqualTo("mg/L");
    }

    @Test
    void doitNeTenirPourCultureQueLeParentDUnAntibiogrammeEnObrEnfantEtTaireUneBiochimieNonSuivie() throws Exception {
        // Arrange
        designerAvecValeur("laboratoire.analyses-culture", "analyse-culture", "HEMOCULTURE", "600-7");
        String enfant = OruFabrique.obr("L-1-ATB", "F", "BC", OruFabrique.PRELEVEMENT) + "|11475-1^1^MRSA|||^L-1&SIL"
                + "\rOBX|1|ST|VAN|||||R";
        String biochimie = groupeAnalyse("B-2", "2160-0^Creatinine^LN", "OBX|1|NM|2160-0^Creatinine^LN||88|umol/L|||||F");
        recevoir(moteur, OruFabrique.oru("ORU-C1").groupes(OruFabrique.groupe("L-1", "F", "BC", "MRSA"), enfant, biochimie).texte())
                .andExpect(jsonPath("$.statut").value("TRAITE"));

        // Act
        List<CulturePublieeVue> cultures = resultatsPatient.cultures(new LocataireId(locataire), patientParDossier(administrateur),
                NOVEMBRE, 10);

        // Assert
        assertThat(cultures).extracting(CulturePublieeVue::resultat).containsExactly(proprietaire().sql(
                "SELECT id FROM laboratoire.resultat WHERE locataire_id = ? AND identifiant_source = 'L-1'").param(locataire)
                .query(UUID.class).single());
        assertThat(proprietaire().sql("SELECT count(*) FROM laboratoire.resultat WHERE locataire_id = ?").param(locataire)
                .query(Long.class).single()).isEqualTo(3);
    }

    /** Groupe OBR d'une analyse (OBR-4 donné) sur le spécimen BC, avec ses OBX. */
    private static String groupeAnalyse(String identifiant, String analyse, String... obx) {
        return String.join("\r", OruFabrique.obr(identifiant, "F", "BC", OruFabrique.PRELEVEMENT)
                .replace("600-7^Culture sanguine^LN", analyse), String.join("\r", obx));
    }

    /** Catalogue désigné pour ce rôle, une valeur et sa correspondance depuis le code du SIL-P ; rend la valeur. */
    private String designerAvecValeur(String role, String codeCatalogue, String code, String codeSource) throws Exception {
        String catalogue = catalogue(administrateur, codeCatalogue);
        String valeur = valeur(administrateur, catalogue, code, codeSource);
        envoyer(administrateur, "/api/v1/referentiels/designations", "{\"role\": \"" + role + "\", \"catalogueId\": \""
                + catalogue + "\"}").andExpect(status().is2xxSuccessful());
        return valeur;
    }

    private static String administrateur(UUID tenant) {
        return Jetons.porteur(tenant, "integration.lire", "integration.administrer", "referentiel.lire",
                "referentiel.administrer", "organisation.lire", "organisation.administrer", "patient.lire", "patient.creer",
                "parcours.lire", "laboratoire.lire", "laboratoire.administrer");
    }

    /** Types d'identifiant, installation, unité URG, connecteur SIL-HULL (SIL-P), catalogues et correspondances du tenant. */
    private Tenant configurer(String jeton) throws Exception {
        envoyer(jeton, "/api/v1/referentiels/types-identifiant", "{\"code\": \"DOSSIER\", \"libelles\": {\"fr-CA\": \"Dossier\"}, "
                + "\"portee\": \"INSTALLATION\", \"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", "
                + "\"caracteresVisibles\": 2, \"estUnique\": true, \"exigeMotifDemasquage\": false}");
        String installation = idCree(envoyer(jeton, "/api/v1/installations",
                "{\"code\": \"HULL\", \"nom\": \"Hôpital de Hull\", \"activeDu\": \"2020-01-01\"}"));
        idCree(envoyer(jeton, "/api/v1/installations/" + installation + "/unites", "{\"code\": \"URG\", \"nom\": \"Urgence\"}"));
        idCree(envoyer(jeton, "/api/v1/integration/connecteurs", "{\"code\": \"SIL-HULL\", \"nom\": \"SIL Hull\", "
                + "\"systemeSource\": \"SIL-P\", \"installationId\": \"" + installation + "\", \"typeDossier\": \"DOSSIER\"}"));
        String specimens = catalogue(jeton, "type-specimen");
        String organismes = catalogue(jeton, "organisme");
        String hemoculture = valeur(jeton, specimens, "HEMOC", "BC");
        String sarm = valeur(jeton, organismes, "SARM", "MRSA");
        return new Tenant(specimens, organismes, hemoculture, sarm);
    }

    private ResultActions designer(String jeton, Tenant designe) throws Exception {
        return envoyer(jeton, PARAMETRES, "{\"catalogueSpecimensId\": \"" + designe.specimens() + "\", \"catalogueOrganismesId\": \""
                + designe.organismes() + "\", \"codesObservationOrganisme\": [\"" + OruFabrique.OBSERVATION_ORGANISME + "\"]}");
    }

    private String catalogue(String jeton, String code) throws Exception {
        return idCree(envoyer(jeton, CATALOGUES, "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}}"));
    }

    /** Valeur du catalogue et sa correspondance depuis le code du SIL-P. */
    private String valeur(String jeton, String catalogue, String code, String codeSource) throws Exception {
        String valeur = idCree(envoyer(jeton, CATALOGUES + "/" + catalogue + "/valeurs", "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"ordre\": 1, \"effetDu\": \"2020-01-01\"}"));
        idCree(envoyer(jeton, CATALOGUES + "/" + catalogue + "/correspondances", "{\"systemeSource\": \"SIL-P\", \"codeSource\": \""
                + codeSource + "\", \"valeurId\": \"" + valeur + "\", \"effetDu\": \"2020-01-01\"}"));
        return valeur;
    }

    private ResultActions recevoir(String jeton, String contenu) throws Exception {
        return mvc.perform(post(RECEPTION).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.TEXT_PLAIN)
                .content(contenu));
    }

    private ResultActions resultats(String jeton, String patient) throws Exception {
        return lire(jeton, "/api/v1/patients/" + patient + "/resultats");
    }

    private String patientParDossier(String jeton) throws Exception {
        return patientsParDossier(jeton).getFirst();
    }

    private List<String> patientsParDossier(String jeton) throws Exception {
        String page = envoyer(jeton, "/api/v1/patients/recherches", "{\"identifiant\": {\"codeType\": \"DOSSIER\", "
                + "\"valeur\": \"H-123\"}}").andReturn().getResponse().getContentAsString();
        return JsonPath.read(page, "$.elements[*].id");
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
