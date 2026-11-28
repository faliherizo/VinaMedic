package ca.vinaitsolution.vinamedic.consommation.api;

import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Antibiotiques d'un usager autour d'un épisode (CA-6, CA-7) : saisie nommée, usager inconnu, permission distincte. */
class AntibiotiquesInfectionControllerTest extends IntegrationPostgres {

    private final UUID tenant = UUID.randomUUID();
    private final String lecteur = Jetons.porteur(tenant, "consommation.usager.lire");
    private String chemin;

    @BeforeEach
    void chargerLeJeu() throws Exception {
        JeuReferenceConsommation.charger(tenant);
        chemin = "/api/v1/patients/" + JeuReferenceConsommation.id(tenant, "P2") + "/antibiotiques-infection";
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
        "sans épisode|joursAvant=5&joursPendant=3|episodeLe|commun.validation.requis",
        "fenêtre avant nulle|episodeLe=2026-07-06&joursAvant=0&joursPendant=3|joursAvant|consommation.fenetre.jours-invalides",
        "fenêtre pendant démesurée|episodeLe=2026-07-06&joursAvant=5&joursPendant=366|joursPendant|consommation.fenetre.jours-invalides",
        "jours illisibles|episodeLe=2026-07-06&joursAvant=cinq&joursPendant=3|joursAvant|commun.validation.format-invalide"
    })
    void doitRefuserUneFenetreInvalideSurLeChampNomme(String cas, String parametres, String champ, String code) throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, chemin + "?" + parametres);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value(champ))
                .andExpect(jsonPath("$.erreurs[0].code").value(code));
    }

    @Test
    void doitTenirPourIntrouvableUnUsagerInconnu() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, "/api/v1/patients/" + UUID.randomUUID()
                + "/antibiotiques-infection?episodeLe=2026-07-06&joursAvant=5&joursPendant=3");

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("consommation.patient.introuvable"));
    }

    @Test
    void doitReserverLaLectureALaPermissionDeLUsager() throws Exception {
        // Arrange
        String indicateurs = Jetons.porteur(tenant, "consommation.lire");

        // Act
        ResultActions reponse = lire(indicateurs, chemin + "?episodeLe=2026-07-06&joursAvant=5&joursPendant=3");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private ResultActions lire(String jeton, String adresse) throws Exception {
        return mvc.perform(get(adresse).header(HttpHeaders.AUTHORIZATION, jeton));
    }
}
