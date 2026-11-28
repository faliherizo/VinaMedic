package ca.vinaitsolution.vinamedic.suivi.domaine;

import ca.vinaitsolution.vinamedic.suivi.domaine.service.ContinuiteAdministrations;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.EcartTolere;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FenetreJours;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.JourAdministre;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PeriodeAntibiotique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.tuple;

/** Règle de continuité d'un antibiotique (VM-08, CA-2) : écart toléré, interruption, débordement de la fenêtre, tri. */
class ContinuiteAdministrationsTest {

    private static final FenetreJours NOVEMBRE = new FenetreJours(LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-14"));
    private static final JourAdministre.Traitement PTZ_IV = new JourAdministre.Traitement("PIP-TAZO", "IV");
    private static final JourAdministre.Traitement VANCO_IV = new JourAdministre.Traitement("VANCO", "IV");
    private static final JourAdministre.Traitement VANCO_PO = new JourAdministre.Traitement("VANCO", "PO");
    private static final JourAdministre.Traitement CEFTRI_IV = new JourAdministre.Traitement("CEFTRI", "IV");
    private final ContinuiteAdministrations continuite = new ContinuiteAdministrations(new EcartTolere(1));

    @Test
    void doitFormerUnePeriodeDeJoursConsecutifs() {
        // Arrange
        List<JourAdministre> jours = List.of(jour(PTZ_IV, "2026-11-04"), jour(PTZ_IV, "2026-11-02"), jour(PTZ_IV, "2026-11-03"));

        // Act
        List<PeriodeAntibiotique> periodes = continuite.periodes(jours, NOVEMBRE);

        // Assert
        assertThat(periodes).singleElement().satisfies(periode -> {
            assertThat(periode.traitement()).isEqualTo(PTZ_IV);
            assertThat(periode.debut()).isEqualTo(LocalDate.parse("2026-11-02"));
            assertThat(periode.fin()).isEqualTo(LocalDate.parse("2026-11-04"));
            assertThat(periode.debordement()).isEqualTo(new PeriodeAntibiotique.Debordement(false, false));
            assertThat(periode.jours()).extracting(JourAdministre::jour).containsExactly(LocalDate.parse("2026-11-02"),
                    LocalDate.parse("2026-11-03"), LocalDate.parse("2026-11-04"));
        });
    }

    @Test
    void doitTolererUnJourSansAdministration() {
        // Arrange
        List<JourAdministre> jours = List.of(jour(VANCO_IV, "2026-11-02"), jour(VANCO_IV, "2026-11-04"), jour(VANCO_IV, "2026-11-06"));

        // Act
        List<PeriodeAntibiotique> periodes = continuite.periodes(jours, NOVEMBRE);

        // Assert
        assertThat(periodes).extracting(PeriodeAntibiotique::debut, PeriodeAntibiotique::fin)
                .containsExactly(tuple(LocalDate.parse("2026-11-02"), LocalDate.parse("2026-11-06")));
    }

    @Test
    void doitInterromprePuisReprendreAuDelaDeLEcartTolere() {
        // Arrange
        List<JourAdministre> jours = List.of(jour(PTZ_IV, "2026-11-02"), jour(PTZ_IV, "2026-11-03"), jour(PTZ_IV, "2026-11-06"),
                jour(PTZ_IV, "2026-11-07"));

        // Act
        List<PeriodeAntibiotique> periodes = continuite.periodes(jours, NOVEMBRE);

        // Assert
        assertThat(periodes).extracting(PeriodeAntibiotique::debut, PeriodeAntibiotique::fin).containsExactly(
                tuple(LocalDate.parse("2026-11-02"), LocalDate.parse("2026-11-03")),
                tuple(LocalDate.parse("2026-11-06"), LocalDate.parse("2026-11-07")));
    }

    @Test
    void doitCouperAuPremierJourSansAdministrationQuandAucunEcartNEstTolere() {
        // Arrange
        ContinuiteAdministrations stricte = new ContinuiteAdministrations(new EcartTolere(0));
        List<JourAdministre> jours = List.of(jour(VANCO_IV, "2026-11-02"), jour(VANCO_IV, "2026-11-04"));

        // Act
        List<PeriodeAntibiotique> periodes = stricte.periodes(jours, NOVEMBRE);

        // Assert
        assertThat(periodes).hasSize(2);
    }

    @Test
    void doitGarderDansLaMemePeriodeDeuxUnitesLeMemeJour() {
        // Arrange
        List<JourAdministre> jours = List.of(jour(PTZ_IV, "2026-11-02"), new JourAdministre(PTZ_IV, LocalDate.parse("2026-11-02"), 1,
                new BigDecimal("500"), "MG"));

        // Act
        List<PeriodeAntibiotique> periodes = continuite.periodes(jours, NOVEMBRE);

        // Assert
        assertThat(periodes).singleElement().satisfies(periode -> assertThat(periode.jours()).hasSize(2));
    }

    @Test
    void doitBornerEtMarquerUnePeriodeQuiDebordeLaFenetre() {
        // Arrange
        List<JourAdministre> jours = List.of(jour(PTZ_IV, "2026-10-31"), jour(PTZ_IV, "2026-11-01"), jour(VANCO_IV, "2026-11-14"),
                jour(VANCO_IV, "2026-11-15"));

        // Act
        List<PeriodeAntibiotique> periodes = continuite.periodes(jours, NOVEMBRE);

        // Assert
        assertThat(periodes).extracting(PeriodeAntibiotique::debut, PeriodeAntibiotique::fin, PeriodeAntibiotique::debordement)
                .containsExactly(
                        tuple(NOVEMBRE.du(), NOVEMBRE.du(), new PeriodeAntibiotique.Debordement(true, false)),
                        tuple(NOVEMBRE.au(), NOVEMBRE.au(), new PeriodeAntibiotique.Debordement(false, true)));
        assertThat(periodes.getFirst().jours()).extracting(JourAdministre::jour).containsExactly(NOVEMBRE.du());
    }

    @Test
    void doitEcarterLesPeriodesHorsDeLaFenetre() {
        // Arrange
        List<JourAdministre> jours = List.of(jour(PTZ_IV, "2026-10-29"), jour(VANCO_IV, "2026-11-16"));

        // Act
        List<PeriodeAntibiotique> periodes = continuite.periodes(jours, NOVEMBRE);

        // Assert
        assertThat(periodes).isEmpty();
    }

    @Test
    void doitTrierParDebutPuisMoleculePuisVoie() {
        // Arrange
        List<JourAdministre> jours = List.of(jour(VANCO_PO, "2026-11-03"), jour(VANCO_IV, "2026-11-03"), jour(PTZ_IV, "2026-11-03"),
                jour(PTZ_IV, "2026-11-08"), jour(CEFTRI_IV, "2026-11-01"));

        // Act
        List<PeriodeAntibiotique> periodes = continuite.periodes(jours, NOVEMBRE);

        // Assert
        assertThat(periodes).extracting(PeriodeAntibiotique::traitement, PeriodeAntibiotique::debut).containsExactly(
                tuple(CEFTRI_IV, LocalDate.parse("2026-11-01")), tuple(PTZ_IV, LocalDate.parse("2026-11-03")),
                tuple(VANCO_IV, LocalDate.parse("2026-11-03")), tuple(VANCO_PO, LocalDate.parse("2026-11-03")),
                tuple(PTZ_IV, LocalDate.parse("2026-11-08")));
    }

    @Test
    void doitNeRienRendreSansAdministration() {
        // Act
        List<PeriodeAntibiotique> periodes = continuite.periodes(List.of(), NOVEMBRE);

        // Assert
        assertThat(periodes).isEmpty();
        assertThat(continuite.ecart()).isEqualTo(new EcartTolere(1));
    }

    @Test
    void doitExigerUnEcartTolere() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ContinuiteAdministrations(null));
    }

    private static JourAdministre jour(JourAdministre.Traitement traitement, String jour) {
        return new JourAdministre(traitement, LocalDate.parse(jour), 3, new BigDecimal("13.5"), "G");
    }
}
