package ca.vinaitsolution.vinamedic.decision.api;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.EvaluerUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.ChirurgieRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique;
import ca.vinaitsolution.vinamedic.decision.infrastructure.DonneesCliniquesEssai;
import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.ConsommationBoiteAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.proprietes.ProprietesDecision;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-11 sur PostgreSQL réel (CA-6 à CA-10) : saisie d'un cas (201, ETag, 400 nommant chaque champ), inscription au dépistage dans
 * la même transaction puis alerte d'antibioprophylaxie par la boîte d'envoi, annulation (If-Match, 428, 409), liste et lecture,
 * conformité d'une période, types du tenant ; 403 par permission, 404 inter-tenant, usager d'un autre tenant refusé (API1).
 */
class ProphylaxieControllerTest extends IntegrationPostgres {

    private static final String CHIRURGIES = "/api/v1/decision/chirurgies";
    private static final String CONFORMITE = "/api/v1/decision/antibioprophylaxie/conformite";
    private static final LocalDate AUJOURDHUI = DonneesCliniquesEssai.AUJOURDHUI;
    private static final LocalDateTime INCISION = AUJOURDHUI.minusDays(2).atTime(8, 0);

    private final UUID tenant = UUID.randomUUID();
    private final LocataireId locataire = new LocataireId(tenant);
    private final DonneesCliniquesEssai donnees = new DonneesCliniquesEssai(tenant);
    private final String pharmacien = Jetons.porteur(tenant, "decision.prophylaxie.lire", "decision.prophylaxie.saisir",
            "decision.alertes.lire");
    private final String lecteur = Jetons.porteur(tenant, "decision.prophylaxie.lire");
    private final String sansDroit = Jetons.porteur(tenant, "decision.alertes.lire");
    private final String voisin = Jetons.porteur(UUID.randomUUID(), "decision.prophylaxie.lire", "decision.prophylaxie.saisir");
    private UUID patient;

    @Autowired
    private RegleRepository regles;

    @Autowired
    private ChirurgieRepository chirurgies;

    @Autowired
    private UniteDeTravail unite;

    @Autowired
    private AlerteRepository alertes;

    @Autowired
    private BoiteDepistage boite;

    @Autowired
    private EvaluerUsagerGestionnaire.Depistage depistage;

    @Autowired
    private EvaluerUsagerGestionnaire.Services services;

    @Autowired
    private ConsommationBoiteAdaptateur.Moyens moyens;

    @BeforeEach
    void preparer() {
        Jetons.inscrire(tenant);
        donnees.echelle();
        donnees.typesChirurgie("ORTHO-PTH", "COLORECTALE");
        patient = donnees.patient();
        regles.ajouter(DecisionFabrique.approuvee(locataire, "PROPHYLAXIE-MOMENT", new ContenuRegle(TypeCritere.PROPHYLAXIE_MOMENT,
                new Parametres(Map.of("fenetreJours", "7", "minutesAvantMax", "60")), "URGENTE", DecisionFabrique.AUJOURDHUI,
                DecisionFabrique.SUGGESTION, 7, true)));
    }

    private String cas(UUID usager, LocalDateTime incision, LocalDateTime fin) {
        return "{\"patientId\": \"" + usager + "\", \"typeChirurgie\": \"ORTHO-PTH\", \"incisionLe\": \"" + incision
                + "\", \"finLe\": \"" + fin + "\"}";
    }

    private ResultActions envoyer(String jeton, String chemin, String version, String corps) throws Exception {
        var requete = post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps);
        return mvc.perform(version == null ? requete : requete.header(HttpHeaders.IF_MATCH, version));
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private String saisi() throws Exception {
        String corps = envoyer(pharmacien, CHIRURGIES, null, cas(patient, INCISION, INCISION.plusHours(2)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(corps, "$.id");
    }

    private ResultActions annuler(String jeton, String id, String version, String motif) throws Exception {
        return envoyer(jeton, CHIRURGIES + "/" + id + "/annulation", version, "{\"motif\": \"" + motif + "\"}");
    }

    private String annule() throws Exception {
        String id = saisi();
        annuler(pharmacien, id, "\"0\"", "Mauvais usager").andExpect(status().isNoContent());
        return id;
    }

    /** Consommation de la boîte limitée au tenant de l'essai (ADR 0048). */
    private void consommer() {
        new ConsommationBoiteAdaptateur((Pagination pagination) -> new Page<>(List.of(tenant.toString()), 1, 1, 1),
                new EvaluerUsagerGestionnaire(regles, alertes, depistage, services), boite,
                new ConsommationBoiteAdaptateur.Moyens(moyens.transaction(), moyens.horloge(), moyens.mesures(),
                        new ProprietesDecision.Boite(true, null, 100, 5, Duration.ZERO, null))).consommer();
    }

    @Test
    void doitSaisirLeCasAvecSonEmplacementEtSonEtiquette() throws Exception {
        // Arrange
        String corps = cas(patient, INCISION, INCISION.plusHours(2));

        // Act
        ResultActions reponse = envoyer(pharmacien, CHIRURGIES, null, corps);

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(header().string(HttpHeaders.LOCATION, startsWith(CHIRURGIES + "/")))
                .andExpect(jsonPath("$.id").isNotEmpty());
    }

    @Test
    void doitRelireLeCasSaisiAvecSonEtiquette() throws Exception {
        // Arrange
        String id = saisi();

        // Act
        ResultActions reponse = lire(lecteur, CHIRURGIES + "/" + id);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.typeChirurgie.code").value("ORTHO-PTH"))
                .andExpect(jsonPath("$.typeChirurgie.libelles['fr-CA']").value("ORTHO-PTH"))
                .andExpect(jsonPath("$.incisionLe").value(INCISION + ":00")).andExpect(jsonPath("$.estAnnulee").value(false))
                .andExpect(jsonPath("$.source").value("SAISIE"));
    }

    @Test
    void doitAlerterParLaBoiteDEnvoiUneChirurgieSansProphylaxie() throws Exception {
        // Arrange
        saisi();
        consommer();

        // Act
        ResultActions reponse = lire(pharmacien, "/api/v1/decision/alertes?patientId=" + patient);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].motif.code").value("decision.motif.prophylaxie-absente"))
                .andExpect(jsonPath("$.elements[0].motif.arguments.typeChirurgie").value("ORTHO-PTH"))
                .andExpect(jsonPath("$.elements[0].strategie").value("PROPHYLAXIE_MOMENT"));
    }

    @Test
    void doitNommerEnUneFoisLUsagerInconnuLeTypeEtLaFinInvalides() throws Exception {
        // Arrange
        String corps = "{\"patientId\": \"" + UUID.randomUUID() + "\", \"typeChirurgie\": \"APPENDICE\", \"incisionLe\": \""
                + INCISION + "\", \"finLe\": \"" + INCISION.minusHours(1) + "\"}";

        // Act
        ResultActions reponse = envoyer(pharmacien, CHIRURGIES, null, corps);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ")
                .value(containsInAnyOrder("patientId", "typeChirurgie", "finLe")));
    }

    @Test
    void doitRefuserLUsagerDUnAutreTenant() throws Exception {
        // Arrange
        UUID ailleurs = UUID.randomUUID();
        Jetons.inscrire(ailleurs);
        UUID usagerAilleurs = new DonneesCliniquesEssai(ailleurs).patient();

        // Act
        ResultActions reponse = envoyer(pharmacien, CHIRURGIES, null, cas(usagerAilleurs, INCISION, INCISION.plusHours(2)));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("patientId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("decision.chirurgie.patient-introuvable"));
    }

    @Test
    void doitRefuserLaSaisieSansPermission() throws Exception {
        // Arrange
        String corps = cas(patient, INCISION, INCISION.plusHours(2));

        // Act
        ResultActions reponse = envoyer(lecteur, CHIRURGIES, null, corps);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitTenirPourIntrouvableLaChirurgieDUnAutreTenant() throws Exception {
        // Arrange
        String id = saisi();

        // Act
        ResultActions reponse = lire(voisin, CHIRURGIES + "/" + id);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("decision.chirurgie.introuvable"));
    }

    @Test
    void doitTenirPourIntrouvableLAnnulationDepuisUnAutreTenant() throws Exception {
        // Arrange
        String id = saisi();

        // Act
        ResultActions reponse = annuler(voisin, id, "\"0\"", "Erreur");

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitAnnulerSurLaVersionLue() throws Exception {
        // Arrange
        String id = saisi();

        // Act
        ResultActions reponse = annuler(pharmacien, id, "\"0\"", "Mauvais usager");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
    }

    @Test
    void doitListerLeCasAnnuleAvecSonMotif() throws Exception {
        // Arrange
        annule();

        // Act
        ResultActions reponse = lire(lecteur, CHIRURGIES + "?patientId=" + patient);

        // Assert
        reponse.andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].estAnnulee").value(true))
                .andExpect(jsonPath("$.elements[0].motifAnnulation").value("Mauvais usager"));
    }

    @Test
    void doitRefuserUneSecondeAnnulation() throws Exception {
        // Arrange
        String id = annule();

        // Act
        ResultActions reponse = annuler(pharmacien, id, "\"1\"", "Encore");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("decision.chirurgie.deja-annulee"));
    }

    @Test
    void doitExigerLaVersionLuePourAnnuler() throws Exception {
        // Arrange
        String id = saisi();

        // Act
        ResultActions reponse = annuler(pharmacien, id, null, "Erreur");

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserUneAnnulationSurUneVersionDepassee() throws Exception {
        // Arrange
        String id = saisi();

        // Act
        ResultActions reponse = annuler(pharmacien, id, "\"4\"", "Erreur");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"));
    }

    @Test
    void doitRendreLaConformiteDeLaPeriode() throws Exception {
        // Arrange
        saisi();

        // Act
        ResultActions reponse = lire(lecteur, CONFORMITE + "?du=" + AUJOURDHUI.minusDays(7) + "&au=" + AUJOURDHUI);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.chirurgies").value(1))
                .andExpect(jsonPath("$.regles[0].regle.code").value("PROPHYLAXIE-MOMENT"))
                .andExpect(jsonPath("$.regles[0].nonConformes").value(1))
                .andExpect(jsonPath("$.regles[0].tauxConformite").value(0.0));
    }

    @Test
    void doitRendreLesTypesDuTenantDansLOrdreDuCatalogue() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, "/api/v1/decision/types-chirurgie");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[0].code").value("ORTHO-PTH"))
                .andExpect(jsonPath("$[1].code").value("COLORECTALE"));
    }

    @Test
    void doitRefuserUnePeriodeDeConformiteInvalide() throws Exception {
        // Arrange
        String chemin = CONFORMITE + "?du=" + AUJOURDHUI + "&au=" + AUJOURDHUI.minusDays(1);

        // Act
        ResultActions reponse = lire(lecteur, chemin);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("au"))
                .andExpect(jsonPath("$.erreurs[0].code").value("decision.prophylaxie.periode-invalide"));
    }

    @Test
    void doitListerLesCasDUnePeriode() throws Exception {
        // Arrange
        saisi();

        // Act
        ResultActions reponse = lire(lecteur, CHIRURGIES + "?du=" + INCISION.toLocalDate() + "&au=" + INCISION.toLocalDate()
                + "&page=1&taille=10");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void doitBornerLaTailleDePage() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, CHIRURGIES + "?taille=101");

        // Assert
        reponse.andExpect(status().isBadRequest());
    }

    @Test
    void doitRefuserLaConformiteSansPermission() throws Exception {
        // Act
        ResultActions reponse = lire(sansDroit, CONFORMITE + "?du=" + AUJOURDHUI + "&au=" + AUJOURDHUI);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLesTypesSansPermission() throws Exception {
        // Act
        ResultActions reponse = lire(sansDroit, "/api/v1/decision/types-chirurgie");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitToutAnnulerSiLUniteDeTravailEchoue() {
        // Arrange
        Chirurgie chirurgie = ProphylaxieFabrique.chirurgie(locataire, new PatientRef(patient));

        // Act & Assert
        assertThatThrownBy(() -> unite.executer(() -> {
            chirurgies.ajouter(chirurgie);
            throw new IllegalStateException("panne");
        })).isInstanceOf(IllegalStateException.class).satisfies(erreur ->
                assertThat(chirurgies.parId(locataire, chirurgie.id())).isEmpty());
    }
}
