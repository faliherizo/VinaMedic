package ca.vinaitsolution.vinamedic.decision.api;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CleAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Emission;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PrioriteAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import ca.vinaitsolution.vinamedic.support.StructureEtSejoursEssai;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-27 sur PostgreSQL réel : lieu de l'usager de chaque alerte (EF-17) — installation et unité courante (ADR 0065) —, portée
 * d'installation de l'utilisateur (règle 8 : un séjour hors portée ne donne aucun lieu), usager sorti, tenant étanche (404), aucune
 * donnée nominative dans le lieu (règle 11).
 */
class UsagerEtLieuAlertesControllerTest extends IntegrationPostgres {

    private static final String ALERTES = "/api/v1/decision/alertes";
    private static final String LIRE = "decision.alertes.lire";
    private static final LocalDate AUJOURDHUI = LocalDate.now(ZoneId.of("America/Toronto"));

    private final UUID locataire = UUID.randomUUID();
    private final UUID installationA = UUID.randomUUID();
    private final UUID installationB = UUID.randomUUID();
    private final UUID uniteA = UUID.randomUUID();
    private final UUID uniteB = UUID.randomUUID();
    private final UUID usagerA = UUID.randomUUID();
    private final UUID usagerB = UUID.randomUUID();
    private final String lecteur = Jetons.porteur(locataire, LIRE);
    private final String lecteurDeA = Jetons.porteurLimite(locataire, installationA, LIRE);
    private final String voisin = Jetons.porteur(UUID.randomUUID(), LIRE);
    private final StructureEtSejoursEssai structure = new StructureEtSejoursEssai(proprietaire(), locataire);

    @Autowired
    private RegleRepository regles;

    @Autowired
    private AlerteRepository alertes;

    @BeforeEach
    void preparerLaStructure() {
        structure.installation(installationA, "Hôpital de Sept-Îles");
        structure.installation(installationB, "Hôpital de Baie-Comeau");
        structure.unite(uniteA, installationA, "Médecine 4e est");
        structure.unite(uniteB, installationB, "Chirurgie");
        structure.admettre(usagerA, installationA, uniteA);
        structure.admettre(usagerB, installationB, uniteB);
    }

    /** Alerte émise aujourd'hui pour une nouvelle règle, au rang de priorité donné ; rend son identifiant. */
    private String emise(String code, int rang, UUID usager) {
        RegleDepistage regle = DecisionFabrique.approuvee(new LocataireId(locataire), code, DecisionFabrique.dureeMax(7,
                DecisionFabrique.AUJOURDHUI));
        regles.ajouter(regle);
        Alerte alerte = Alerte.emettre(new Alerte.Identite(new AlerteId(UUID.randomUUID()), new CleAlerte(new LocataireId(locataire),
                new PatientRef(usager), regle.id())), new Emission(1, TypeCritere.DUREE_DEPASSEE, new PrioriteAlerte("P" + rang, rang),
                new Motif("decision.motif.duree-depassee", Map.of("molecule", "MERO", "jours", "9", "seuil", "7")),
                DecisionFabrique.SUGGESTION), AUJOURDHUI, Instant.now());
        alertes.ajouter(alerte);
        return alerte.id().valeur().toString();
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private static String code(UUID installation) {
        return "I-" + installation.toString().substring(0, 6);
    }

    @Test
    void doitLocaliserLUsagerDeChaqueAlerteParSonInstallationEtSonUnite() throws Exception {
        // Arrange
        emise("DANS-A", 1, usagerA);
        emise("DANS-B", 2, usagerB);

        // Act
        ResultActions reponse = lire(lecteur, ALERTES);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[0].patientId").value(usagerA.toString()))
                .andExpect(jsonPath("$.elements[0].lieu.installationId").value(installationA.toString()))
                .andExpect(jsonPath("$.elements[0].lieu.installationCode").value(code(installationA)))
                .andExpect(jsonPath("$.elements[0].lieu.uniteId").value(uniteA.toString()))
                .andExpect(jsonPath("$.elements[0].lieu.uniteNom").value("Médecine 4e est"))
                .andExpect(jsonPath("$.elements[1].lieu.uniteNom").value("Chirurgie"));
    }

    @Test
    void doitNeDonnerQueDesDonneesDOrganisationDansLeLieu() throws Exception {
        // Arrange
        emise("DANS-A", 1, usagerA);

        // Act
        ResultActions reponse = lire(lecteur, ALERTES);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements[0].lieu.*", containsInAnyOrder(installationA.toString(),
                code(installationA), uniteA.toString(), "Médecine 4e est")));
    }

    @Test
    void doitTaireLeLieuDUnUsagerQuiSejourneHorsDeLaPorteeDInstallation() throws Exception {
        // Arrange
        emise("DANS-A", 1, usagerA);
        emise("DANS-B", 2, usagerB);

        // Act
        ResultActions reponse = lire(lecteurDeA, ALERTES);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[0].lieu.uniteNom").value("Médecine 4e est"))
                .andExpect(jsonPath("$.elements[1].patientId").value(usagerB.toString()))
                .andExpect(jsonPath("$.elements[1].lieu").doesNotExist());
    }

    @Test
    void doitNeDonnerAucunLieuAUnUsagerSorti() throws Exception {
        // Arrange
        emise("DANS-A", 1, usagerA);
        structure.sortir(usagerA);

        // Act
        ResultActions reponse = lire(lecteur, ALERTES);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].lieu").doesNotExist());
    }

    @Test
    void doitLireUneAlerteAvecLeLieuDeSonUsager() throws Exception {
        // Arrange
        String alerte = emise("DANS-B", 1, usagerB);

        // Act
        ResultActions reponse = lire(lecteur, ALERTES + "/" + alerte);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.lieu.installationCode").value(code(installationB)))
                .andExpect(jsonPath("$.lieu.uniteNom").value("Chirurgie"));
    }

    @Test
    void doitTaireLeLieuDUneAlerteLueHorsDeLaPorteeDInstallation() throws Exception {
        // Arrange
        String alerte = emise("DANS-B", 1, usagerB);

        // Act
        ResultActions reponse = lire(lecteurDeA, ALERTES + "/" + alerte);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.id").value(alerte)).andExpect(jsonPath("$.lieu").doesNotExist());
    }

    @Test
    void doitTenirPourIntrouvableLAlerteDUnAutreTenant() throws Exception {
        // Arrange
        String alerte = emise("DANS-A", 1, usagerA);

        // Act
        ResultActions reponse = lire(voisin, ALERTES + "/" + alerte);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitNeRienRendreDesAlertesNiDesLieuxAUnAutreTenant() throws Exception {
        // Arrange
        emise("DANS-A", 1, usagerA);

        // Act
        ResultActions reponse = lire(voisin, ALERTES);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }
}
