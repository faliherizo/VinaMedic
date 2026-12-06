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
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-26 sur PostgreSQL réel : filtres combinés des alertes (EF-04), unité courante de l'usager (ADR 0065), choix proposés, portée
 * d'installation de l'utilisateur (MT-07 : une unité hors portée ne révèle rien), tenant étanche, refus nommés et 422 au-delà de la
 * borne des usagers en séjour.
 */
class FiltresAlertesControllerTest extends IntegrationPostgres {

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
    }

    /** Alerte émise aujourd'hui pour une nouvelle règle, au rang de priorité donné. */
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

    /** Un usager en séjour dans chaque installation, chacun visé par une alerte. */
    private String[] uneAlerteParInstallation() {
        structure.admettre(usagerA, installationA, uniteA);
        structure.admettre(usagerB, installationB, uniteB);
        return new String[] {emise("DANS-A", 1, usagerA), emise("DANS-B", 2, usagerB)};
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    @Test
    void doitCombinerDesFiltresAValeursMultiples() throws Exception {
        // Arrange
        String urgente = emise("URGENTE", 1, usagerA);
        String moyenne = emise("MOYENNE", 2, UUID.randomUUID());
        emise("FAIBLE", 3, UUID.randomUUID());

        // Act
        ResultActions reponse = lire(lecteur, ALERTES + "?etat=NOUVELLE&etat=VUE&priorite=P1&priorite=P2&priorite=P3"
                + "&regle=URGENTE&regle=MOYENNE");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[0].id").value(urgente)).andExpect(jsonPath("$.elements[1].id").value(moyenne));
    }

    @Test
    void doitFiltrerParLUniteOuLUsagerSejourneAujourdhui() throws Exception {
        // Arrange
        String[] alertesParInstallation = uneAlerteParInstallation();

        // Act
        ResultActions reponse = lire(lecteur, ALERTES + "?unite=" + uniteA + "&unite=" + UUID.randomUUID());

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].id").value(alertesParInstallation[0]));
    }

    @Test
    void doitNeRienRendreAUnAutreTenantQuiFiltreParLaMemeUnite() throws Exception {
        // Arrange
        uneAlerteParInstallation();

        // Act
        ResultActions reponse = lire(voisin, ALERTES + "?unite=" + uniteA);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitTaireLUsagerDUneUniteHorsDeLaPorteeDInstallation() throws Exception {
        // Arrange
        uneAlerteParInstallation();

        // Act
        ResultActions reponse = lire(lecteurDeA, ALERTES + "?unite=" + uniteB);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitNeRetenirQueLesUnitesDeLaPorteeDInstallation() throws Exception {
        // Arrange
        String[] alertesParInstallation = uneAlerteParInstallation();

        // Act
        ResultActions reponse = lire(lecteurDeA, ALERTES + "?unite=" + uniteA + "&unite=" + uniteB);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].id").value(alertesParInstallation[0]));
    }

    @Test
    void doitRefuserChaqueFiltreMalFormeEnNommantSonChamp() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, ALERTES + "?unite=illisible&priorite=P%201&regle=minuscules");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs", hasSize(3)))
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'unite')].code").value("decision.alerte.filtre.unite-invalide"))
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'priorite')].code").value("decision.alerte.filtre.priorite-invalide"))
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'regle')].code").value("decision.alerte.filtre.regle-invalide"));
    }

    @Test
    void doitRefuserExplicitementDesUnitesTropPeuplees() throws Exception {
        // Arrange
        structure.peupler(installationA, uniteA, usagerA, 1_001);

        // Act
        ResultActions reponse = lire(lecteur, ALERTES + "?unite=" + uniteA);

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("decision.alerte.filtre.unites-trop-peuplees"));
    }

    @Test
    void doitProposerLesUnitesAvecLeurInstallationEtLesReglesDuTenant() throws Exception {
        // Arrange
        emise("DUREE", 1, usagerA);

        // Act
        ResultActions reponse = lire(lecteur, ALERTES + "/options");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.regles[0].code").value("DUREE"))
                .andExpect(jsonPath("$.unites[*].id", containsInAnyOrder(uniteA.toString(), uniteB.toString())))
                .andExpect(jsonPath("$.unites[?(@.id == '" + uniteA + "')].installationNom").value("Hôpital de Sept-Îles"));
    }

    @Test
    void doitTaireLesUnitesEtLesReglesDuTenantAUnAutreTenant() throws Exception {
        // Arrange
        emise("DUREE", 1, usagerA);

        // Act
        ResultActions reponse = lire(voisin, ALERTES + "/options");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.unites", hasSize(0))).andExpect(jsonPath("$.regles", hasSize(0)));
    }

    @Test
    void doitNeProposerQueLesUnitesDeLaPorteeDInstallation() throws Exception {
        // Act
        ResultActions reponse = lire(lecteurDeA, ALERTES + "/options");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.unites", hasSize(1)))
                .andExpect(jsonPath("$.unites[0].id").value(uniteA.toString()));
    }
}
