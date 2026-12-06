package ca.vinaitsolution.vinamedic.intervention.api;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;
import ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.DonneesInterventionEssai;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-12 sur PostgreSQL réel (CA-1 à CA-7) : consignation typée, en réponse à une alerte qui passe à « traitée » dans la même
 * transaction ; suivi daté et correction motivée sous If-Match (428, 409) ; liste filtrée ; journal de preuve ; 403 par
 * permission, 404 inter-tenant, 400 nommant le champ, 422 sans catalogues.
 */
class InterventionsControllerTest extends IntegrationPostgres {

    private static final String INTERVENTIONS = "/api/v1/intervention/interventions";
    private static final LocalDate AUJOURDHUI = LocalDate.now(ZoneId.of("America/Toronto"));

    private final UUID locataire = UUID.randomUUID();
    private final UUID patient = UUID.randomUUID();
    private final String pharmacienne = Jetons.porteur(locataire, "intervention.lire", "intervention.creer", "intervention.modifier",
            "decision.alertes.traiter");
    private final String lectrice = Jetons.porteur(locataire, "intervention.lire");
    private final String voisine = Jetons.porteur(UUID.randomUUID(), "intervention.lire", "intervention.creer",
            "intervention.modifier");
    private final DonneesInterventionEssai donnees = new DonneesInterventionEssai(proprietaire(), locataire);

    @Autowired
    private RegleRepository regles;

    @Autowired
    private AlerteRepository alertes;

    @Autowired
    private InterventionRepository interventions;

    @Autowired
    private SejourRepository sejours;

    @BeforeEach
    void preparer() {
        donnees.usager(patient);
        donnees.catalogues();
    }

    private String alerte(UUID usager) {
        RegleDepistage regle = DecisionFabrique.approuvee(new LocataireId(locataire), "R" + UUID.randomUUID().toString()
                .substring(0, 8).toUpperCase(), DecisionFabrique.dureeMax(7, DecisionFabrique.AUJOURDHUI));
        regles.ajouter(regle);
        Alerte alerte = DecisionFabrique.alerte(new LocataireId(locataire), new PatientRef(usager), regle.id());
        alertes.ajouter(alerte);
        return alerte.id().valeur().toString();
    }

    private static String corps(UUID usager, String alerte, String type, String resultat) {
        return "{\"patientId\": " + (usager == null ? "null" : "\"" + usager + "\"") + ", \"alerteId\": "
                + (alerte == null ? "null" : "\"" + alerte + "\"") + ", \"type\": \"" + type
                + "\", \"recommandation\": \"Passer à la ceftriaxone\", \"resultat\": " + (resultat == null ? "null" : "\"" + resultat + "\"")
                + "}";
    }

    private ResultActions envoyer(String jeton, String chemin, String version, String corps) throws Exception {
        MockHttpServletRequestBuilder requete = post(chemin).header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON).content(corps);
        return mvc.perform(version == null ? requete : requete.header(HttpHeaders.IF_MATCH, version));
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private String consignee() throws Exception {
        String reponse = envoyer(pharmacienne, INTERVENTIONS, null, corps(patient, null, "DESESCALADE", null))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(reponse, "$.id");
    }

    private String suivi(String resultat) {
        return "{\"date\": \"" + AUJOURDHUI + "\", \"commentaire\": \"Prescripteur joint\", \"resultat\": \"" + resultat + "\"}";
    }

    private String etatAlerte(String alerte) {
        return proprietaire().sql("SELECT etat FROM decision.alerte WHERE id = ?").params(UUID.fromString(alerte))
                .query(String.class).single();
    }

    @Test
    void doitConsignerUneInterventionTypeeEnAttenteEtLaJournaliser() throws Exception {
        // Act
        ResultActions reponse = envoyer(pharmacienne, INTERVENTIONS, null, corps(patient, null, "DESESCALADE", null));

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(header().exists(HttpHeaders.LOCATION)).andExpect(jsonPath("$.id").isNotEmpty());
        assertThat(donnees.compter("intervention.entree")).isEqualTo(1);
        assertThat(proprietaire().sql("SELECT nature FROM audit.consultation_sensible WHERE locataire_id = ?").params(locataire)
                .query(String.class).list()).containsExactly("INTERVENTION_CONSIGNEE");
    }

    @Test
    void doitLireLInterventionSonHistoriqueEtSonEtiquette() throws Exception {
        // Arrange
        String id = consignee();

        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "/" + id);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.type.code").value("DESESCALADE"))
                .andExpect(jsonPath("$.type.libelles['fr-CA']").value("Désescalade"))
                .andExpect(jsonPath("$.resultat").isEmpty()).andExpect(jsonPath("$.du").value(AUJOURDHUI.toString()))
                .andExpect(jsonPath("$.consigneePar").value("Utilisateur de test")).andExpect(jsonPath("$.historique", hasSize(1)))
                .andExpect(jsonPath("$.historique[0].nature").value("CONSIGNATION"))
                .andExpect(jsonPath("$.historique[0].texte").value("Passer à la ceftriaxone"));
    }

    @Test
    void doitTairLeSujetDUnAuteurSansCompte() throws Exception {
        // Arrange
        Intervention intervention = InterventionFabrique.consignee(new LocataireId(locataire));
        interventions.ajouter(intervention);

        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "/" + intervention.id().valeur());

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.consigneePar").isEmpty())
                .andExpect(jsonPath("$.historique[0].par").isEmpty())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("pharmacienne"))));
    }

    @Test
    void doitTraiterLAlerteDansLaMemeTransaction() throws Exception {
        // Arrange
        String alerte = alerte(patient);

        // Act
        ResultActions reponse = envoyer(pharmacienne, INTERVENTIONS, "\"0\"", corps(patient, alerte, "DESESCALADE", "ACCEPTEE"));

        // Assert
        reponse.andExpect(status().isCreated());
        assertThat(etatAlerte(alerte)).isEqualTo("TRAITEE");
        assertThat(proprietaire().sql("SELECT alerte_id FROM intervention.intervention WHERE locataire_id = ?").params(locataire)
                .query(UUID.class).single()).isEqualTo(UUID.fromString(alerte));
    }

    @Test
    void doitRefuserDeCloreUneAlerteSansLaPermissionDeTraiterLesAlertes() throws Exception {
        // Arrange
        String alerte = alerte(patient);
        String sansTraiter = Jetons.porteur(locataire, "intervention.lire", "intervention.creer");

        // Act
        ResultActions reponse = envoyer(sansTraiter, INTERVENTIONS, "\"0\"", corps(patient, alerte, "DESESCALADE", null));

        // Assert
        reponse.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("decision.alerte.traitement-interdit"));
        assertThat(donnees.compter("intervention.intervention")).isZero();
        assertThat(etatAlerte(alerte)).isEqualTo("NOUVELLE");
    }

    @Test
    void doitRendreLAlerteOuverteQuandLAjoutDeLInterventionEchoueApresSaCloture() throws Exception {
        // Arrange
        String alerte = alerte(patient);
        proprietaire().sql("INSERT INTO intervention.intervention (locataire_id, id, patient_id, alerte_id, du, type_code, recommandation, "
                + "entrees, consignee_le, consignee_par, modifie_le) VALUES (?, ?, ?, ?, CURRENT_DATE, 'ARRET', 'Déjà', 1, now(), 'x', now())")
                .params(locataire, UUID.randomUUID(), patient, UUID.fromString(alerte)).update();

        // Act
        ResultActions reponse = envoyer(pharmacienne, INTERVENTIONS, "\"0\"", corps(patient, alerte, "DESESCALADE", null));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("intervention.alerte.deja-traitee"));
        assertThat(etatAlerte(alerte)).isEqualTo("NOUVELLE");
        assertThat(donnees.compter("intervention.intervention")).isEqualTo(1);
    }

    @Test
    void doitExigerLaVersionDeLAlerte() throws Exception {
        // Arrange
        String alerte = alerte(patient);

        // Act
        ResultActions reponse = envoyer(pharmacienne, INTERVENTIONS, null, corps(patient, alerte, "DESESCALADE", null));

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitNeRienEcrireQuandLAlerteAChangeEntreTemps() throws Exception {
        // Arrange
        String alerte = alerte(patient);
        envoyer(Jetons.porteur(locataire, "decision.alertes.traiter"), "/api/v1/decision/alertes/" + alerte + "/vue", "\"0\"", "{}");

        // Act
        ResultActions reponse = envoyer(pharmacienne, INTERVENTIONS, "\"0\"", corps(patient, alerte, "DESESCALADE", null));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"));
        assertThat(donnees.compter("intervention.intervention")).isZero();
        assertThat(etatAlerte(alerte)).isEqualTo("VUE");
    }

    @Test
    void doitRefuserLAlerteDUnAutreUsager() throws Exception {
        // Arrange
        String alerte = alerte(UUID.randomUUID());

        // Act
        ResultActions reponse = envoyer(pharmacienne, INTERVENTIONS, "\"0\"", corps(patient, alerte, "DESESCALADE", null));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("decision.alerte.introuvable"));
        assertThat(donnees.compter("intervention.intervention")).isZero();
    }

    @Test
    void doitRefuserUneSecondeInterventionSurUneAlerteTraitee() throws Exception {
        // Arrange
        String alerte = alerte(patient);
        envoyer(pharmacienne, INTERVENTIONS, "\"0\"", corps(patient, alerte, "DESESCALADE", null));

        // Act
        ResultActions reponse = envoyer(pharmacienne, INTERVENTIONS, "\"1\"", corps(patient, alerte, "ARRET", null));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("decision.alerte.etat-incompatible"));
        assertThat(donnees.compter("intervention.intervention")).isEqualTo(1);
    }

    @Test
    void doitNommerLesChampsRefuses() throws Exception {
        // Act
        ResultActions reponse = envoyer(pharmacienne, INTERVENTIONS, null, corps(UUID.randomUUID(), null, "INCONNU", "PERDUE"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ")
                .value(org.hamcrest.Matchers.containsInAnyOrder("patientId", "type", "resultat")));
    }

    @Test
    void doitExigerLesCataloguesDesignes() throws Exception {
        // Arrange
        UUID autre = UUID.randomUUID();
        new DonneesInterventionEssai(proprietaire(), autre).usager(patient);

        // Act
        ResultActions reponse = envoyer(Jetons.porteur(autre, "intervention.creer"), INTERVENTIONS, null,
                corps(patient, null, "DESESCALADE", null));

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("intervention.parametres.catalogues-non-designes"));
    }

    @Test
    void doitAjouterUnSuiviDateEtRendreLaNouvelleEtiquette() throws Exception {
        // Arrange
        String id = consignee();

        // Act
        ResultActions reponse = envoyer(pharmacienne, INTERVENTIONS + "/" + id + "/suivis", "\"0\"", suivi("ACCEPTEE"));

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        lire(lectrice, INTERVENTIONS + "/" + id).andExpect(jsonPath("$.resultat.code").value("ACCEPTEE"))
                .andExpect(jsonPath("$.dernierSuiviDu").value(AUJOURDHUI.toString()))
                .andExpect(jsonPath("$.historique[1].nature").value("SUIVI"));
    }

    @Test
    void doitExigerIfMatchPourUnSuivi() throws Exception {
        // Arrange
        String id = consignee();

        // Act
        ResultActions reponse = envoyer(pharmacienne, INTERVENTIONS + "/" + id + "/suivis", null, suivi("ACCEPTEE"));

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserUnSuiviSurUneVersionDepassee() throws Exception {
        // Arrange
        String id = consignee();
        envoyer(pharmacienne, INTERVENTIONS + "/" + id + "/suivis", "\"0\"", suivi("REFUSEE"));

        // Act
        ResultActions reponse = envoyer(pharmacienne, INTERVENTIONS + "/" + id + "/suivis", "\"0\"", suivi("ACCEPTEE"));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"));
        assertThat(donnees.compter("intervention.entree")).isEqualTo(2);
    }

    @Test
    void doitCorrigerParUneEntreeMotivee() throws Exception {
        // Arrange
        String id = consignee();

        // Act
        ResultActions reponse = envoyer(pharmacienne, INTERVENTIONS + "/" + id + "/corrections", "\"0\"",
                "{\"motif\": \"Type mal choisi\", \"type\": \"ARRET\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(lectrice, INTERVENTIONS + "/" + id).andExpect(jsonPath("$.type.code").value("ARRET"))
                .andExpect(jsonPath("$.historique[0].type.code").value("DESESCALADE"))
                .andExpect(jsonPath("$.historique[1].motif").value("Type mal choisi"));
        assertThat(proprietaire().sql("SELECT nature FROM audit.consultation_sensible WHERE locataire_id = ? ORDER BY horodatage")
                .params(locataire).query(String.class).list()).containsExactly("INTERVENTION_CONSIGNEE", "INTERVENTION_CORRIGEE");
    }

    @Test
    void doitRefuserUneCorrectionSansEffet() throws Exception {
        // Arrange
        String id = consignee();

        // Act
        ResultActions reponse = envoyer(pharmacienne, INTERVENTIONS + "/" + id + "/corrections", "\"0\"",
                "{\"motif\": \"Rien\", \"type\": \"DESESCALADE\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("correction"));
    }

    @Test
    void doitListerLesInterventionsEnAttenteDeLUsager() throws Exception {
        // Arrange
        String enAttente = consignee();
        envoyer(pharmacienne, INTERVENTIONS, null, corps(patient, null, "ARRET", "REFUSEE"));

        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "?patientId=" + patient + "&enAttente=true&type=DESESCALADE");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].id").value(enAttente))
                .andExpect(jsonPath("$.elements[0].entrees").value(1));
    }

    @Test
    void doitCombinerTypesResultatsPeriodeEtUniteDeLUsager() throws Exception {
        // Arrange
        UUID unite = UUID.randomUUID();
        sejours.ajouter(Sejour.admettre(new SejourId(UUID.randomUUID()), new LocataireId(locataire), new ContexteSejour(
                new ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef(patient), new InstallationRef(UUID.randomUUID()),
                new NumeroVisite("V-" + UUID.randomUUID().toString().substring(0, 8))), new Mouvement(new UniteRef(unite),
                LocalDateTime.parse("2026-11-01T09:00"), NatureMouvement.ADMISSION)));
        String retenue = consignee();
        envoyer(pharmacienne, INTERVENTIONS, null, corps(patient, null, "ARRET", "REFUSEE"));
        UUID ailleurs = UUID.randomUUID();
        donnees.usager(ailleurs);
        envoyer(pharmacienne, INTERVENTIONS, null, corps(ailleurs, null, "DESESCALADE", null));

        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "?type=DESESCALADE&type=SUSPENSION&unite=" + unite + "&du=" + AUJOURDHUI
                + "&au=" + AUJOURDHUI);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].id").value(retenue));
        lire(lectrice, INTERVENTIONS + "?au=" + AUJOURDHUI.minusDays(1)).andExpect(jsonPath("$.total").value(0));
        lire(voisine, INTERVENTIONS + "?unite=" + unite).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRefuserUneDateIllisibleEtUnePeriodeInverseeEnNommantLesChamps() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "?du=2026-13-01&type=minuscule&unite=illisible");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs", hasSize(3)))
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'du')].code").value("intervention.filtre.date-invalide"))
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'type')].code").value("intervention.filtre.type-invalide"))
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'unite')].code").value("intervention.filtre.unite-invalide"));
        lire(lectrice, INTERVENTIONS + "?du=" + AUJOURDHUI + "&au=" + AUJOURDHUI.minusDays(1)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("au"))
                .andExpect(jsonPath("$.erreurs[0].code").value("intervention.filtre.periode-inversee"));
    }

    @Test
    void doitProposerLesUnitesDuTenantAuxFiltres() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "/options");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.unites").isArray());
        lire(Jetons.porteur(locataire, "decision.alertes.lire"), INTERVENTIONS + "/options").andExpect(status().isForbidden());
    }

    @Test
    void doitFiltrerParResultatEtBornerLaTailleDePage() throws Exception {
        // Arrange
        envoyer(pharmacienne, INTERVENTIONS, null, corps(patient, null, "ARRET", "REFUSEE"));

        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "?resultat=REFUSEE&taille=101");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("taille"));
    }

    @Test
    void doitListerLesCataloguesDuTenant() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, "/api/v1/intervention/catalogues");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.types[0].code").value("DESESCALADE"))
                .andExpect(jsonPath("$.types[0].estEnVigueur").value(true))
                .andExpect(jsonPath("$.resultats[1].libelles['fr-CA']").value("Refusée"));
    }

    @Test
    void doitTenirPourIntrouvableLInterventionDUnAutreTenant() throws Exception {
        // Arrange
        String id = consignee();

        // Act
        ResultActions reponse = lire(voisine, INTERVENTIONS + "/" + id);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("intervention.introuvable"));
    }

    @Test
    void doitRefuserLeSuiviSansPermissionModifier() throws Exception {
        // Arrange
        String id = consignee();

        // Act
        ResultActions reponse = envoyer(Jetons.porteur(locataire, "intervention.lire", "intervention.creer"),
                INTERVENTIONS + "/" + id + "/suivis", "\"0\"", suivi("ACCEPTEE"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaConsignationSansPermissionCreer() throws Exception {
        // Act
        ResultActions reponse = envoyer(lectrice, INTERVENTIONS, null, corps(patient, null, "DESESCALADE", null));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaLectureSansPermissionLire() throws Exception {
        // Act
        ResultActions reponse = lire(Jetons.porteur(locataire, "intervention.creer"), INTERVENTIONS);

        // Assert
        reponse.andExpect(status().isForbidden());
    }
}
