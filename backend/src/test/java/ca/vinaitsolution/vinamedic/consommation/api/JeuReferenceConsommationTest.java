package ca.vinaitsolution.vinamedic.consommation.api;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.port.ConsommationAntimicrobiens;
import ca.vinaitsolution.vinamedic.consommation.application.vue.AntibiotiquesInfectionVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.CriteresConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.FenetreInfectionVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LigneConsommationVue;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CA-2 : chaque valeur du jeu de référence de la fiche (§9), calculée à la main, rendue au centième près par l'API sur
 * PostgreSQL réel (adaptateurs, RLS, rôle applicatif) ; révision de DDD (CA-3), non calculables (CA-4), transfert dans la
 * journée (CA-5), fenêtres d'EF-26 (CA-6), isolation (CA-7), port publié (CA-8).
 */
class JeuReferenceConsommationTest extends IntegrationPostgres {

    private static final String INDICATEURS = "/api/v1/consommation/indicateurs?du=2026-07-01&au=2026-07-10";
    private final UUID tenant = UUID.randomUUID();
    private final String lecteur = Jetons.porteur(tenant, "consommation.lire", "consommation.usager.lire");

    @Autowired
    private ConsommationAntimicrobiens port;

    @BeforeEach
    void chargerLeJeu() throws Exception {
        JeuReferenceConsommation.charger(tenant);
    }

    @Test
    void doitRendreLesIndicateursDeChaqueUniteEtDuTotal() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, INDICATEURS + "&regrouperPar=UNITE");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.joursPresence").value(22))
                .andExpect(jsonPath("$.total.ddd").value(9.10)).andExpect(jsonPath("$.total.dddPour1000").value(413.69))
                .andExpect(jsonPath("$.total.dot").value(13)).andExpect(jsonPath("$.total.dotPour1000").value(590.91))
                .andExpect(jsonPath("$.total.lot").value(12)).andExpect(jsonPath("$.total.lotPour1000").value(545.45))
                .andExpect(jsonPath("$.total.administrations").value(17))
                .andExpect(jsonPath("$.total.administrationsSansDdd").value(2))
                .andExpect(jsonPath("$.lignes.total").value(2))
                .andExpect(jsonPath("$.lignes.elements[0].unite.code").value("A"))
                .andExpect(jsonPath("$.lignes.elements[0].unite.nom").value("Unité A"))
                .andExpect(jsonPath("$.lignes.elements[0].joursPresence").value(9))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.ddd").value(3.69))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.dddPour1000").value(410.05))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.dotPour1000").value(666.67))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.lotPour1000").value(666.67))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.administrations").value(7))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.administrationsSansDdd").value(0))
                .andExpect(jsonPath("$.lignes.elements[1].unite.code").value("B"))
                .andExpect(jsonPath("$.lignes.elements[1].joursPresence").value(13))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.ddd").value(5.41))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.dddPour1000").value(416.21))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.dot").value(8))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.dotPour1000").value(615.38))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.lot").value(7))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.lotPour1000").value(538.46))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.administrations").value(10))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.administrationsSansDdd").value(2));
    }

    @Test
    void doitRendreChaqueMoleculeAuCentieme() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, INDICATEURS + "&regrouperPar=MOLECULE");

        // Assert
        reponse.andExpect(jsonPath("$.lignes.elements[*].molecule.code").value(
                        org.hamcrest.Matchers.contains("AMOX", "CEFTRI", "FOSFO", "PIP-TAZO", "VANCO")))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.ddd").value(4.33))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.dddPour1000").value(196.97))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.lot").value(5))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.lotPour1000").value(227.27))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.lotPour1000").value(90.91))
                .andExpect(jsonPath("$.lignes.elements[2].indicateurs.lotPour1000").value(45.45))
                .andExpect(jsonPath("$.lignes.elements[3].indicateurs.lot").value(3))
                .andExpect(jsonPath("$.lignes.elements[3].indicateurs.lotPour1000").value(136.36))
                .andExpect(jsonPath("$.lignes.elements[4].indicateurs.lotPour1000").value(90.91))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.dotPour1000").value(227.27))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.administrations").value(6))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.dddPour1000").value(90.91))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.ddd").value(2.00))
                .andExpect(jsonPath("$.lignes.elements[2].indicateurs.dddPour1000").value(0.00))
                .andExpect(jsonPath("$.lignes.elements[2].indicateurs.dotPour1000").value(45.45))
                .andExpect(jsonPath("$.lignes.elements[2].indicateurs.administrationsSansDdd").value(1))
                .andExpect(jsonPath("$.lignes.elements[3].molecule.abreviation").value("P/T"))
                .andExpect(jsonPath("$.lignes.elements[3].molecule.libelles['fr-CA']").value("Pipéracilline-tazobactam"))
                .andExpect(jsonPath("$.lignes.elements[3].molecule.classeAtc").value("J01CR"))
                .andExpect(jsonPath("$.lignes.elements[3].indicateurs.ddd").value(1.14))
                .andExpect(jsonPath("$.lignes.elements[3].indicateurs.dddPour1000").value(51.95))
                .andExpect(jsonPath("$.lignes.elements[3].indicateurs.dotPour1000").value(136.36))
                .andExpect(jsonPath("$.lignes.elements[3].indicateurs.administrations").value(5))
                .andExpect(jsonPath("$.lignes.elements[3].indicateurs.administrationsSansDdd").value(1))
                .andExpect(jsonPath("$.lignes.elements[4].indicateurs.ddd").value(1.63))
                .andExpect(jsonPath("$.lignes.elements[4].indicateurs.dddPour1000").value(73.86))
                .andExpect(jsonPath("$.lignes.elements[4].indicateurs.dotPour1000").value(90.91))
                .andExpect(jsonPath("$.lignes.elements[4].indicateurs.administrations").value(3))
                .andExpect(jsonPath("$.lignes.elements[0].joursPresence").value(22));
    }

    @Test
    void doitVentilerUneMoleculeParVoieAvecLaDddEnVigueurAChaqueJour() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, INDICATEURS + "&molecule=AMOX&regrouperPar=MOLECULE&regrouperPar=VOIE");

        // Assert
        reponse.andExpect(jsonPath("$.lignes.elements", hasSize(2)))
                .andExpect(jsonPath("$.lignes.elements[0].voie").value("IV"))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.ddd").value(0.33))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.dddPour1000").value(15.15))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.dotPour1000").value(45.45))
                .andExpect(jsonPath("$.lignes.elements[1].voie").value("PO"))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.ddd").value(4.00))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.dddPour1000").value(181.82))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.dotPour1000").value(181.82))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.administrations").value(5))
                .andExpect(jsonPath("$.regrouperPar").value(org.hamcrest.Matchers.contains("MOLECULE", "VOIE")));
    }

    @Test
    void doitFiltrerParPrefixeDeClasseAtc() throws Exception {
        // Act
        ResultActions classe = lire(lecteur, INDICATEURS + "&classeAtc=J01D");

        // Assert
        classe.andExpect(jsonPath("$.joursPresence").value(22)).andExpect(jsonPath("$.total.ddd").value(2.00))
                .andExpect(jsonPath("$.total.dddPour1000").value(90.91)).andExpect(jsonPath("$.total.dot").value(2))
                .andExpect(jsonPath("$.total.lotPour1000").value(90.91)).andExpect(jsonPath("$.lignes.total").value(0));
    }

    @Test
    void doitFiltrerParUniteEtSignalerAPartLaDoseHorsSejour() throws Exception {
        // Arrange
        String uniteA = JeuReferenceConsommation.id(tenant, "A").toString();

        // Act
        ResultActions unite = lire(lecteur, INDICATEURS + "&unite=" + uniteA);

        // Assert
        unite.andExpect(jsonPath("$.joursPresence").value(9))
                .andExpect(jsonPath("$.total.dddPour1000").value(410.05)).andExpect(jsonPath("$.total.dotPour1000").value(666.67))
                .andExpect(jsonPath("$.total.lotPour1000").value(666.67)).andExpect(jsonPath("$.total.administrations").value(7))
                .andExpect(jsonPath("$.nonCalculables", hasSize(1)))
                .andExpect(jsonPath("$.nonCalculables[0].motif").value("HORS_SEJOUR_NON_ATTRIBUABLE"))
                .andExpect(jsonPath("$.nonCalculables[0].administrations").value(1))
                .andExpect(jsonPath("$.nonCalculables[0].molecules[0]").value("CEFTRI"));
    }

    @Test
    void doitSignalerChaqueAdministrationNonCalculable() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, INDICATEURS);

        // Assert
        reponse.andExpect(jsonPath("$.nonCalculables", hasSize(3)))
                .andExpect(jsonPath("$.nonCalculables[0].motif").value("DDD_ABSENTE"))
                .andExpect(jsonPath("$.nonCalculables[0].administrations").value(1))
                .andExpect(jsonPath("$.nonCalculables[0].molecules[0]").value("FOSFO"))
                .andExpect(jsonPath("$.nonCalculables[1].motif").value("UNITE_NON_CONVERTIBLE"))
                .andExpect(jsonPath("$.nonCalculables[1].administrations").value(1))
                .andExpect(jsonPath("$.nonCalculables[2].administrations").value(1))
                .andExpect(jsonPath("$.nonCalculables[1].molecules[0]").value("PIP-TAZO"))
                .andExpect(jsonPath("$.nonCalculables[2].motif").value("SEJOUR_INCONNU"))
                .andExpect(jsonPath("$.nonCalculables[2].molecules[0]").value("CEFTRI"))
                .andExpect(jsonPath("$.lignes.total").value(0));
    }

    @Test
    void doitNePasReecrireLePasseApresUneRevisionDeDdd() throws Exception {
        // Arrange
        JeuReferenceConsommation.executer("INSERT INTO pharmacie.ddd_reference (locataire_id, antimicrobien_id, voie, effet_du, "
                + "quantite, unite) VALUES ('" + tenant + "', '" + JeuReferenceConsommation.id(tenant, "AMOX")
                + "', 'PO', DATE '2026-12-01', 3, 'G')");

        // Act
        ResultActions reponse = lire(lecteur, INDICATEURS + "&molecule=AMOX&voie=PO");

        // Assert
        reponse.andExpect(jsonPath("$.total.ddd").value(4.00)).andExpect(jsonPath("$.total.dddPour1000").value(181.82));
    }

    @Test
    void doitRendreLesAntibiotiquesAvantEtPendantLInfection() throws Exception {
        // Arrange
        UUID p2 = JeuReferenceConsommation.id(tenant, "P2");

        // Act
        ResultActions reponse = lire(lecteur, "/api/v1/patients/" + p2
                + "/antibiotiques-infection?episodeLe=2026-07-06&joursAvant=5&joursPendant=3");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.episodeLe").value("2026-07-06"))
                .andExpect(jsonPath("$.avant.du").value("2026-07-01")).andExpect(jsonPath("$.avant.au").value("2026-07-05"))
                .andExpect(jsonPath("$.avant.lot").value(1))
                .andExpect(jsonPath("$.avant.molecules", hasSize(1)))
                .andExpect(jsonPath("$.avant.molecules[0].molecule.code").value("AMOX"))
                .andExpect(jsonPath("$.avant.molecules[0].jours").value(1))
                .andExpect(jsonPath("$.avant.molecules[0].administrations").value(2))
                .andExpect(jsonPath("$.avant.molecules[0].ddd").value(2.00))
                .andExpect(jsonPath("$.avant.molecules[0].voies[0]").value("PO"))
                .andExpect(jsonPath("$.pendant.du").value("2026-07-06")).andExpect(jsonPath("$.pendant.au").value("2026-07-08"))
                .andExpect(jsonPath("$.pendant.lot").value(3))
                .andExpect(jsonPath("$.pendant.molecules[*].molecule.code").value(
                        org.hamcrest.Matchers.contains("AMOX", "FOSFO", "PIP-TAZO")))
                .andExpect(jsonPath("$.pendant.molecules[0].jours").value(2))
                .andExpect(jsonPath("$.pendant.molecules[0].ddd").value(1.67))
                .andExpect(jsonPath("$.pendant.molecules[0].premierJour").value("2026-07-06"))
                .andExpect(jsonPath("$.pendant.molecules[0].dernierJour").value("2026-07-07"))
                .andExpect(jsonPath("$.pendant.molecules[1].ddd").value(nullValue()))
                .andExpect(jsonPath("$.pendant.molecules[1].administrationsSansDdd").value(1))
                .andExpect(jsonPath("$.pendant.molecules[2].administrations").value(2))
                .andExpect(jsonPath("$.pendant.molecules[2].ddd").value(0.29))
                .andExpect(jsonPath("$.pendant.molecules[2].administrationsSansDdd").value(1));
    }

    @Test
    void doitTenirLaConsommationDUnAutreTenantPourInvisible() throws Exception {
        // Arrange
        String autre = Jetons.porteur(UUID.randomUUID(), "consommation.lire", "consommation.usager.lire");

        // Act
        ResultActions reponse = lire(autre, INDICATEURS + "&regrouperPar=UNITE");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.joursPresence").value(0))
                .andExpect(jsonPath("$.total.administrations").value(0))
                .andExpect(jsonPath("$.total.dddPour1000").value(nullValue()))
                .andExpect(jsonPath("$.lignes.total").value(0)).andExpect(jsonPath("$.nonCalculables", hasSize(0)));
    }

    @Test
    void doitTenirPourIntrouvableLUsagerDUnAutreTenant() throws Exception {
        // Arrange
        String autre = Jetons.porteur(UUID.randomUUID(), "consommation.lire", "consommation.usager.lire");

        // Act
        ResultActions reponse = lire(autre, "/api/v1/patients/" + JeuReferenceConsommation.id(tenant, "P2")
                + "/antibiotiques-infection?episodeLe=2026-07-06&joursAvant=5&joursPendant=3");

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("consommation.patient.introuvable"));
    }

    @Test
    void doitServirLeMemeCalculAuPortPublie() {
        // Arrange
        CriteresConsommationVue criteres = new CriteresConsommationVue(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 10),
                Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), List.of("UNITE"), Set.of());

        // Act
        ConsommationVue vue = port.calculer(new LocataireId(tenant), criteres);

        // Assert
        assertThat(vue.total().dddPour1000()).contains(new BigDecimal("413.69"));
        assertThat(vue.lignes()).extracting(LigneConsommationVue::joursPresence).containsExactly(9L, 13L);
    }

    @Test
    void doitServirLesFenetresDeLUsagerAuPortPublie() {
        // Arrange
        String p2 = JeuReferenceConsommation.id(tenant, "P2").toString();

        // Act
        Optional<AntibiotiquesInfectionVue> usager = port.autourDeLEpisode(new LocataireId(tenant), p2,
                new FenetreInfectionVue(LocalDate.of(2026, 7, 6), 5, 3));

        // Assert
        assertThat(usager).hasValueSatisfying(antibiotiques -> assertThat(antibiotiques.pendant().lot()).isEqualTo(3));
    }

    @Test
    void doitAppliquerLaDddReviseeAPartirDeSaDateDEffetDansLaPeriode() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, INDICATEURS + "&molecule=AMOX&voie=PO&regrouperPar=UNITE");

        // Assert
        reponse.andExpect(jsonPath("$.total.ddd").value(4.00)).andExpect(jsonPath("$.total.dddPour1000").value(181.82))
                .andExpect(jsonPath("$.lignes.elements[0].unite.code").value("A"))
                .andExpect(jsonPath("$.lignes.elements[0].indicateurs.ddd").value(0.00))
                .andExpect(jsonPath("$.lignes.elements[1].unite.code").value("B"))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.ddd").value(4.00))
                .andExpect(jsonPath("$.lignes.elements[1].indicateurs.administrations").value(5));
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }
}
