package ca.vinaitsolution.vinamedic.intervention.api;

import ca.vinaitsolution.vinamedic.intervention.infrastructure.DonneesInterventionEssai;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import ca.vinaitsolution.vinamedic.support.StructureEtSejoursEssai;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-26 sur PostgreSQL réel : filtres combinés des interventions (EF-04) — types, résultats, période, unité courante de l'usager
 * (ADR 0065) — choix proposés, portée d'installation de l'utilisateur (MT-07), tenant étanche, refus nommés et 422 au-delà de la
 * borne des usagers en séjour.
 */
class FiltresInterventionsControllerTest extends IntegrationPostgres {

    private static final String INTERVENTIONS = "/api/v1/intervention/interventions";
    private static final String LIRE = "intervention.lire";
    private static final LocalDate AUJOURDHUI = LocalDate.now(ZoneId.of("America/Toronto"));

    private final UUID locataire = UUID.randomUUID();
    private final UUID installationA = UUID.randomUUID();
    private final UUID installationB = UUID.randomUUID();
    private final UUID uniteA = UUID.randomUUID();
    private final UUID uniteB = UUID.randomUUID();
    private final UUID usagerA = UUID.randomUUID();
    private final UUID usagerB = UUID.randomUUID();
    private final String pharmacienne = Jetons.porteur(locataire, LIRE, "intervention.creer");
    private final String lectrice = Jetons.porteur(locataire, LIRE);
    private final String lectriceDeA = Jetons.porteurLimite(locataire, installationA, LIRE);
    private final String voisine = Jetons.porteur(UUID.randomUUID(), LIRE);
    private final DonneesInterventionEssai donnees = new DonneesInterventionEssai(proprietaire(), locataire);
    private final StructureEtSejoursEssai structure = new StructureEtSejoursEssai(proprietaire(), locataire);

    @BeforeEach
    void preparer() {
        donnees.usager(usagerA);
        donnees.usager(usagerB);
        donnees.catalogues();
        structure.installation(installationA, "Hôpital de Sept-Îles");
        structure.installation(installationB, "Hôpital de Baie-Comeau");
        structure.unite(uniteA, installationA, "Médecine 4e est");
        structure.unite(uniteB, installationB, "Chirurgie");
    }

    private String consignee(UUID usager, String type, String resultat) throws Exception {
        String corps = "{\"patientId\": \"" + usager + "\", \"alerteId\": null, \"type\": \"" + type
                + "\", \"recommandation\": \"Passer à la ceftriaxone\", \"resultat\": " + (resultat == null ? "null" : "\"" + resultat + "\"")
                + "}";
        String reponse = mvc.perform(post(INTERVENTIONS).header(HttpHeaders.AUTHORIZATION, pharmacienne)
                .contentType(MediaType.APPLICATION_JSON).content(corps)).andReturn().getResponse().getContentAsString();
        return JsonPath.read(reponse, "$.id");
    }

    /** Un usager en séjour dans chaque installation, chacun visé par une intervention. */
    private String[] uneInterventionParInstallation() throws Exception {
        structure.admettre(usagerA, installationA, uniteA);
        structure.admettre(usagerB, installationB, uniteB);
        return new String[] {consignee(usagerA, "DESESCALADE", null), consignee(usagerB, "DESESCALADE", null)};
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    @Test
    void doitCombinerTypesPeriodeEtUniteDeLUsager() throws Exception {
        // Arrange
        String[] interventionsParInstallation = uneInterventionParInstallation();
        consignee(usagerA, "ARRET", "REFUSEE");

        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "?type=DESESCALADE&type=SUSPENSION&unite=" + uniteA + "&du=" + AUJOURDHUI
                + "&au=" + AUJOURDHUI);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].id").value(interventionsParInstallation[0]));
    }

    @Test
    void doitExclureLesInterventionsHorsDeLaPeriode() throws Exception {
        // Arrange
        uneInterventionParInstallation();

        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "?au=" + AUJOURDHUI.minusDays(1));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitNeRienRendreAUneAutreTenanteQuiFiltreParLaMemeUnite() throws Exception {
        // Arrange
        uneInterventionParInstallation();

        // Act
        ResultActions reponse = lire(voisine, INTERVENTIONS + "?unite=" + uniteA);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitTaireLUsagerDUneUniteHorsDeLaPorteeDInstallation() throws Exception {
        // Arrange
        uneInterventionParInstallation();

        // Act
        ResultActions reponse = lire(lectriceDeA, INTERVENTIONS + "?unite=" + uniteB);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitNeRetenirQueLesUnitesDeLaPorteeDInstallation() throws Exception {
        // Arrange
        String[] interventionsParInstallation = uneInterventionParInstallation();

        // Act
        ResultActions reponse = lire(lectriceDeA, INTERVENTIONS + "?unite=" + uniteA + "&unite=" + uniteB);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].id").value(interventionsParInstallation[0]));
    }

    @Test
    void doitRefuserChaqueFiltreIllisibleEnNommantSonChamp() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "?du=2026-13-01&type=minuscule&unite=illisible");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs", hasSize(3)))
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'du')].code").value("intervention.filtre.date-invalide"))
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'type')].code").value("intervention.filtre.type-invalide"))
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'unite')].code").value("intervention.filtre.unite-invalide"));
    }

    @Test
    void doitRefuserUnePeriodeInverseeSurLeChampAu() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "?du=" + AUJOURDHUI + "&au=" + AUJOURDHUI.minusDays(1));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("au"))
                .andExpect(jsonPath("$.erreurs[0].code").value("intervention.filtre.periode-inversee"));
    }

    @Test
    void doitRefuserExplicitementDesUnitesTropPeuplees() throws Exception {
        // Arrange
        structure.peupler(installationA, uniteA, usagerA, 1_001);

        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "?unite=" + uniteA);

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("intervention.filtre.unites-trop-peuplees"));
    }

    @Test
    void doitProposerLesUnitesDuTenantAvecLeurInstallation() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "/options");

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.unites[*].id", containsInAnyOrder(uniteA.toString(), uniteB.toString())))
                .andExpect(jsonPath("$.unites[?(@.id == '" + uniteB + "')].installationNom").value("Hôpital de Baie-Comeau"));
    }

    @Test
    void doitTaireLesUnitesDuTenantAUneAutreTenante() throws Exception {
        // Act
        ResultActions reponse = lire(voisine, INTERVENTIONS + "/options");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.unites", hasSize(0)));
    }

    @Test
    void doitNeProposerQueLesUnitesDeLaPorteeDInstallation() throws Exception {
        // Act
        ResultActions reponse = lire(lectriceDeA, INTERVENTIONS + "/options");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.unites", hasSize(1)))
                .andExpect(jsonPath("$.unites[0].id").value(uniteA.toString()));
    }

    @Test
    void doitReserverLesChoixALaPermissionDeLecture() throws Exception {
        // Act
        ResultActions reponse = lire(Jetons.porteur(locataire, "decision.alertes.lire"), INTERVENTIONS + "/options");

        // Assert
        reponse.andExpect(status().isForbidden());
    }
}
