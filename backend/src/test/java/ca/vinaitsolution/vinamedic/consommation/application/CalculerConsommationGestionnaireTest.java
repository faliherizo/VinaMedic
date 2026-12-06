package ca.vinaitsolution.vinamedic.consommation.application;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.consommation.application.requete.CalculerConsommationRequete;
import ca.vinaitsolution.vinamedic.consommation.doublure.SourcesFixes;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.CalculerConsommationGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.CriteresConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LieuConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LigneConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.MoleculeConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.NonCalculableVue;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.VolumeDepasse;
import ca.vinaitsolution.vinamedic.consommation.doublure.ConversionUnitesMemoire;
import ca.vinaitsolution.vinamedic.consommation.doublure.SourcesConsommationMemoire;
import ca.vinaitsolution.vinamedic.consommation.doublure.SourcesDepassees;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPopulationVue;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.consommation.application.SourcesApplication.P1;
import static ca.vinaitsolution.vinamedic.consommation.application.SourcesApplication.P2;
import static ca.vinaitsolution.vinamedic.consommation.application.SourcesApplication.TENANT;
import static ca.vinaitsolution.vinamedic.consommation.application.SourcesApplication.UNITE_A;
import static ca.vinaitsolution.vinamedic.consommation.application.SourcesApplication.administrer;
import static ca.vinaitsolution.vinamedic.consommation.application.SourcesApplication.criteres;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Calcul de la consommation par le gestionnaire, sources lues par les doublures des ports (séquence S3, CA-1, CA-4). */
class CalculerConsommationGestionnaireTest {

    private final SourcesConsommationMemoire sources = SourcesApplication.sources();
    private final ConversionUnitesMemoire conversions = SourcesApplication.conversions();

    private CalculerConsommationGestionnaire gestionnaire() {
        return new CalculerConsommationGestionnaire(new SourcesFixes(sources, sources, sources,
                conversions), sources);
    }

    private CalculerConsommationGestionnaire depasse(SourcesDepassees depassees, boolean administrations) {
        return new CalculerConsommationGestionnaire(new SourcesFixes(sources,
                administrations ? depassees : sources, administrations ? sources : depassees, conversions), sources);
    }

    @Test
    void doitCalculerChaqueUniteNommeeEtLeTotalDeLaPopulation() {
        // Arrange
        administrer(sources, P1, "PIP-TAZO 4", "2026-07-02T08:00");
        administrer(sources, P1, "PIP-TAZO 4", "2026-07-07T08:00");
        administrer(sources, P2, "CEFTRI 2", "2026-07-03T08:00");

        // Act
        ConsommationVue vue = gestionnaire().traiter(new CalculerConsommationRequete(TENANT, criteres(List.of("UNITE"))));

        // Assert
        assertThat(vue.joursPresence()).isEqualTo(20);
        assertThat(vue.axes()).containsExactly("UNITE");
        assertThat(vue.total().dddPour1000()).contains(new BigDecimal("78.57"));
        assertThat(vue.total().dotPour1000()).contains(new BigDecimal("150.00"));
        assertThat(vue.lignes()).extracting(ligne -> ligne.unite().flatMap(LieuConsommationVue::code).orElseThrow())
                .containsExactly("A", "B");
        assertThat(vue.lignes()).extracting(LigneConsommationVue::joursPresence).containsExactly(5L, 15L);
        assertThat(vue.lignes().getFirst().unite().flatMap(LieuConsommationVue::nom)).contains("Unité A");
        assertThat(vue.lignes().get(1).indicateurs().dddPour1000()).contains(new BigDecimal("85.71"));
        assertThat(vue.lignes().get(1).indicateurs().lotPour1000()).contains(new BigDecimal("133.33"));
        assertThat(vue.nonCalculables()).isEmpty();
    }

    @Test
    void doitNommerLaMoleculeDuReferentielEtOrdonnerLesAxesDemandes() {
        // Arrange
        sources.administrer(TENANT, new AdministrationPopulationVue(P2, Optional.empty(), "CEFTRI", new BigDecimal("100"), "ML",
                "IV", LocalDateTime.of(2026, 7, 3, 8, 0), LocalDate.of(2026, 7, 3), Optional.empty()));

        // Act
        ConsommationVue vue = gestionnaire().traiter(new CalculerConsommationRequete(TENANT,
                criteres(List.of("VOIE", "MOLECULE"))));

        // Assert
        assertThat(vue.axes()).containsExactly("MOLECULE", "VOIE");
        assertThat(vue.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.molecule()).contains(new MoleculeConsommationVue("CEFTRI", Optional.of("CRO"),
                    Map.of("fr-CA", "Ceftriaxone"), Optional.of("J01DD")));
            assertThat(ligne.voie()).contains("IV");
            assertThat(ligne.indicateurs().ddd()).isEqualByComparingTo("0.00");
            assertThat(ligne.indicateurs().administrationsSansDdd()).isEqualTo(1);
        });
        assertThat(vue.nonCalculables()).containsExactly(new NonCalculableVue("UNITE_NON_CONVERTIBLE", 1, List.of("CEFTRI")));
    }

    @Test
    void doitGarderIdentifieUnLieuRetireEtUneMoleculeHorsReferentiel() {
        // Arrange
        UUID retiree = UUID.fromString("00000000-0000-4000-8000-0000000000dd");
        UUID p3 = UUID.fromString("00000000-0000-4000-8000-0000000000f3");
        sources.presence(TENANT, new PresenceUniteVue(UUID.fromString("00000000-0000-4000-8000-0000000005e3"), p3,
                SourcesApplication.H1, retiree, LocalDateTime.of(2026, 7, 9, 8, 0), LocalDateTime.MAX));
        administrer(sources, p3, "FOSFO 4", "2026-07-09T10:00");

        // Act
        ConsommationVue vue = gestionnaire().traiter(new CalculerConsommationRequete(TENANT,
                new CriteresConsommationVue(SourcesApplication.DU, SourcesApplication.AU, Set.of(), Set.of(retiree.toString()), Set.of(),
                        Set.of(), Set.of(), List.of("UNITE", "MOLECULE"), Set.of())));

        // Assert
        assertThat(vue.joursPresence()).isEqualTo(2);
        assertThat(vue.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.unite()).contains(new LieuConsommationVue(retiree, Optional.empty(), Optional.empty()));
            assertThat(ligne.molecule()).contains(new MoleculeConsommationVue("FOSFO", Optional.empty(), Map.of(),
                    Optional.empty()));
        });
        assertThat(vue.nonCalculables()).extracting(NonCalculableVue::motif).containsExactly("DDD_ABSENTE");
    }

    @Test
    void doitNeLireQueLesMoleculesDeLaClasseDemandee() {
        // Arrange
        administrer(sources, P1, "PIP-TAZO 4", "2026-07-02T08:00");
        administrer(sources, P2, "CEFTRI 2", "2026-07-03T08:00");

        // Act
        ConsommationVue vue = gestionnaire().traiter(new CalculerConsommationRequete(TENANT,
                new CriteresConsommationVue(SourcesApplication.DU, SourcesApplication.AU, Set.of(), Set.of(), Set.of(),
                        Set.of("J01D"), Set.of(), List.of(), Set.of())));

        // Assert
        assertThat(vue.total().administrations()).isEqualTo(1);
        assertThat(vue.total().ddd()).isEqualByComparingTo("1.00");
        assertThat(vue.lignes()).isEmpty();
    }

    @Test
    void doitNeLireAucuneAdministrationQuandAucuneMoleculeNEstRetenue() {
        // Arrange
        CalculerConsommationGestionnaire gestionnaire = depasse(new SourcesDepassees(), true);

        // Act
        ConsommationVue vue = gestionnaire.traiter(new CalculerConsommationRequete(TENANT,
                new CriteresConsommationVue(SourcesApplication.DU, SourcesApplication.AU, Set.of(), Set.of(UNITE_A.toString()),
                        Set.of("ABSENTE"), Set.of(), Set.of(), List.of(), Set.of())));

        // Assert
        assertThat(vue.total().administrations()).isZero();
        assertThat(vue.joursPresence()).isEqualTo(5);
    }

    @Test
    void doitRefuserLeCalculQuandLesAdministrationsDepassentLaLimite() {
        // Arrange
        CalculerConsommationGestionnaire gestionnaire = depasse(new SourcesDepassees(), true);

        // Act & Assert
        assertThatThrownBy(() -> gestionnaire.traiter(new CalculerConsommationRequete(TENANT, criteres(List.of()))))
                .isInstanceOf(VolumeDepasse.class);
    }

    @Test
    void doitRefuserLeCalculQuandLesPresencesDepassentLaLimite() {
        // Arrange
        CalculerConsommationGestionnaire gestionnaire = depasse(new SourcesDepassees(), false);

        // Act & Assert
        assertThatThrownBy(() -> gestionnaire.traiter(new CalculerConsommationRequete(TENANT, criteres(List.of()))))
                .isInstanceOf(VolumeDepasse.class);
    }

    @Test
    void doitRapporterToutesLesErreursDesCriteresEnUneFois() {
        // Arrange
        CriteresConsommationVue criteres = new CriteresConsommationVue(null, LocalDate.of(2026, 7, 1), Set.of(), Set.of(),
                Set.of("minuscule"), Set.of(), Set.of(), List.of("SEXE"), Set.of());

        // Act & Assert
        assertThatThrownBy(() -> gestionnaire().traiter(new CalculerConsommationRequete(TENANT, criteres)))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                        .extracting(ErreurChamp::champ).containsExactly("du", "molecule", "regrouperPar"));
    }

    @Test
    void doitRefuserLeCalculQuandLeReferentielDepasseSaBorne() {
        // Arrange
        CalculerConsommationGestionnaire gestionnaire = new CalculerConsommationGestionnaire(new SourcesFixes(
                new SourcesDepassees(), sources, sources, conversions), sources);

        // Act & Assert
        assertThatThrownBy(() -> gestionnaire.traiter(new CalculerConsommationRequete(TENANT, criteres(List.of()))))
                .isInstanceOf(VolumeDepasse.class);
    }

    @Test
    void doitSignalerAPartLaDoseHorsSejourSousUnFiltreDeLieu() {
        // Arrange
        administrer(sources, UUID.fromString("00000000-0000-4000-8000-0000000000f9"), "CEFTRI 2", "2026-07-03T08:00");
        administrer(sources, P1, "PIP-TAZO 4", "2026-07-02T08:00");

        // Act
        ConsommationVue vue = gestionnaire().traiter(new CalculerConsommationRequete(TENANT,
                new CriteresConsommationVue(SourcesApplication.DU, SourcesApplication.AU, Set.of(), Set.of(UNITE_A.toString()),
                        Set.of(), Set.of(), Set.of(), List.of(), Set.of())));

        // Assert
        assertThat(vue.total().administrations()).isEqualTo(1);
        assertThat(vue.nonCalculables()).containsExactly(new NonCalculableVue("HORS_SEJOUR_NON_ATTRIBUABLE", 1,
                List.of("CEFTRI")));
    }

    @Test
    void doitRefuserUnIdentifiantDeLieuIllisibleSurSonChamp() {
        // Arrange
        CriteresConsommationVue criteres = new CriteresConsommationVue(SourcesApplication.DU, SourcesApplication.AU,
                Set.of("H1"), Set.of(UNITE_A.toString(), "A"), Set.of(), Set.of(), Set.of(), List.of(), Set.of());

        // Act & Assert
        assertThatThrownBy(() -> gestionnaire().traiter(new CalculerConsommationRequete(TENANT, criteres)))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                        .containsExactly(new ErreurChamp("installation", "consommation.filtre.lieu-invalide"),
                                new ErreurChamp("unite", "consommation.filtre.lieu-invalide")));
    }

    @Test
    void doitPaginerLesLignesSansToucherAuTotal() {
        // Arrange
        administrer(sources, P1, "PIP-TAZO 4", "2026-07-02T08:00");
        administrer(sources, P2, "CEFTRI 2", "2026-07-03T08:00");
        ConsommationVue vue = gestionnaire().traiter(new CalculerConsommationRequete(TENANT, criteres(List.of("MOLECULE"))));

        // Act
        Page<LigneConsommationVue> page = vue.page(new Pagination(2, 1));

        // Assert
        assertThat(page.elements()).extracting(ligne -> ligne.molecule().orElseThrow().code()).containsExactly("PIP-TAZO");
        assertThat(page.total()).isEqualTo(2);
        assertThat(vue.page(new Pagination(5, 1)).elements()).isEmpty();
    }
}
