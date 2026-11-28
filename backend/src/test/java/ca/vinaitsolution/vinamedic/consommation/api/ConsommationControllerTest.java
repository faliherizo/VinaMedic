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

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Indicateurs et dimensions de la consommation (CA-1, CA-7) : pagination des lignes, refus par permission, saisie nommée. */
class ConsommationControllerTest extends IntegrationPostgres {

    private static final String INDICATEURS = "/api/v1/consommation/indicateurs";
    private final UUID tenant = UUID.randomUUID();
    private final String lecteur = Jetons.porteur(tenant, "consommation.lire");

    @BeforeEach
    void chargerLeJeu() throws Exception {
        JeuReferenceConsommation.charger(tenant);
    }

    @Test
    void doitPaginerLesLignesCalculees() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, INDICATEURS + "?du=2026-07-01&au=2026-07-10&regrouperPar=MOLECULE&page=2&taille=2");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.lignes.total").value(5))
                .andExpect(jsonPath("$.lignes.totalPages").value(3)).andExpect(jsonPath("$.lignes.page").value(2))
                .andExpect(jsonPath("$.lignes.elements[*].molecule.code").value(contains("FOSFO", "PIP-TAZO")))
                .andExpect(jsonPath("$.lignes.elements[0].unite").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.total.administrations").value(17));
    }

    @Test
    void doitRendreUnePageVideAuDelaDesLignes() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, INDICATEURS + "?du=2026-07-01&au=2026-07-10&regrouperPar=UNITE&page=9");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.lignes.elements", hasSize(0)))
                .andExpect(jsonPath("$.lignes.total").value(2));
    }

    @Test
    void doitProposerLesDimensionsDuTenant() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, "/api/v1/consommation/dimensions");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.installations[0].code").value("H1"))
                .andExpect(jsonPath("$.installations[0].unites[*].code").value(contains("A", "B")))
                .andExpect(jsonPath("$.molecules[*].code").value(contains("AMOX", "CEFTRI", "FOSFO", "PIP-TAZO", "VANCO")))
                .andExpect(jsonPath("$.classesAtc").value(contains("J01CA", "J01CR", "J01DD", "J01XA", "J01XX")))
                .andExpect(jsonPath("$.voies").value(contains("IV", "PO")));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
        "sans début|au=2026-07-10|du|commun.validation.requis",
        "début illisible|du=juillet&au=2026-07-10|du|commun.validation.format-invalide",
        "période inversée|du=2026-07-10&au=2026-07-01|au|consommation.periode.inversee",
        "période de plus d'un an|du=2025-07-01&au=2026-07-02|au|consommation.periode.trop-longue",
        "installation illisible|du=2026-07-01&au=2026-07-10&installation=H1|installation|consommation.filtre.lieu-invalide",
        "unité illisible|du=2026-07-01&au=2026-07-10&unite=A|unite|consommation.filtre.lieu-invalide",
        "molécule mal formée|du=2026-07-01&au=2026-07-10&molecule=amox|molecule|consommation.filtre.molecule-invalide",
        "classe mal formée|du=2026-07-01&au=2026-07-10&classeAtc=J1|classeAtc|consommation.filtre.classe-atc-invalide",
        "voie mal formée|du=2026-07-01&au=2026-07-10&voie=iv|voie|consommation.filtre.voie-invalide",
        "ventilation inconnue|du=2026-07-01&au=2026-07-10&regrouperPar=SEXE|regrouperPar|consommation.regroupement.invalide",
        "taille démesurée|du=2026-07-01&au=2026-07-10&taille=101|taille|commun.pagination.taille-invalide"
    })
    void doitRefuserUneSaisieInvalideSurLeChampNomme(String cas, String parametres, String champ, String code) throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, INDICATEURS + "?" + parametres);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value(champ))
                .andExpect(jsonPath("$.erreurs[0].code").value(code));
    }

    @Test
    void doitRefuserUnePeriodeDePlusDUnAn() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, INDICATEURS + "?du=2026-01-01&au=2027-01-02");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("au"));
    }

    @Test
    void doitReserverLesIndicateursEtLesDimensionsALaPermissionDeLecture() throws Exception {
        // Arrange
        String usager = Jetons.porteur(tenant, "consommation.usager.lire", "consommation.parametrer");

        // Act
        ResultActions reponse = lire(usager, INDICATEURS + "?du=2026-07-01&au=2026-07-10");

        // Assert
        reponse.andExpect(status().isForbidden());
        lire(usager, "/api/v1/consommation/dimensions").andExpect(status().isForbidden());
        lire(usager, "/api/v1/consommation/conversions").andExpect(status().isForbidden());
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }
}
