package ca.vinaitsolution.vinamedic.intervention.api;

import ca.vinaitsolution.vinamedic.intervention.infrastructure.DonneesInterventionEssai;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import ca.vinaitsolution.vinamedic.support.StructureEtSejoursEssai;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-27 sur PostgreSQL réel : lieu de l'usager de chaque intervention listée (EF-13, EF-17) — installation et unité courante
 * (ADR 0065) —, portée d'installation de l'utilisateur (règle 8), usager sorti, tenant étanche.
 */
class UsagerEtLieuInterventionsControllerTest extends IntegrationPostgres {

    private static final String INTERVENTIONS = "/api/v1/intervention/interventions";
    private static final String LIRE = "intervention.lire";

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
    void preparer() throws Exception {
        donnees.usager(usagerA);
        donnees.usager(usagerB);
        donnees.catalogues();
        structure.installation(installationA, "Hôpital de Sept-Îles");
        structure.installation(installationB, "Hôpital de Baie-Comeau");
        structure.unite(uniteA, installationA, "Médecine 4e est");
        structure.unite(uniteB, installationB, "Chirurgie");
        structure.admettre(usagerA, installationA, uniteA);
        structure.admettre(usagerB, installationB, uniteB);
        consigner(usagerA);
        consigner(usagerB);
    }

    private void consigner(UUID usager) throws Exception {
        String corps = "{\"patientId\": \"" + usager + "\", \"alerteId\": null, \"type\": \"DESESCALADE\", "
                + "\"recommandation\": \"Passer à la ceftriaxone\", \"resultat\": null}";
        mvc.perform(post(INTERVENTIONS).header(HttpHeaders.AUTHORIZATION, pharmacienne).contentType(MediaType.APPLICATION_JSON)
                .content(corps)).andExpect(status().isCreated());
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    @Test
    void doitLocaliserLUsagerDeChaqueIntervention() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "?patientId=" + usagerA);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].lieu.installationId").value(installationA.toString()))
                .andExpect(jsonPath("$.elements[0].lieu.installationCode").value("I-" + installationA.toString().substring(0, 6)))
                .andExpect(jsonPath("$.elements[0].lieu.uniteId").value(uniteA.toString()))
                .andExpect(jsonPath("$.elements[0].lieu.uniteNom").value("Médecine 4e est"));
    }

    @Test
    void doitTaireLeLieuDUnUsagerQuiSejourneHorsDeLaPorteeDInstallation() throws Exception {
        // Act
        ResultActions reponse = lire(lectriceDeA, INTERVENTIONS + "?patientId=" + usagerB);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].patientId").value(usagerB.toString()))
                .andExpect(jsonPath("$.elements[0].lieu").doesNotExist());
    }

    @Test
    void doitRendreLeLieuDUnUsagerDeLaPorteeDInstallation() throws Exception {
        // Act
        ResultActions reponse = lire(lectriceDeA, INTERVENTIONS + "?patientId=" + usagerA);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].lieu.uniteNom").value("Médecine 4e est"));
    }

    @Test
    void doitNeDonnerAucunLieuAUnUsagerSorti() throws Exception {
        // Arrange
        structure.sortir(usagerB);

        // Act
        ResultActions reponse = lire(lectrice, INTERVENTIONS + "?patientId=" + usagerB);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].lieu").doesNotExist());
    }

    @Test
    void doitNeRienRendreDesInterventionsNiDesLieuxAUneAutreTenante() throws Exception {
        // Act
        ResultActions reponse = lire(voisine, INTERVENTIONS);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }
}
