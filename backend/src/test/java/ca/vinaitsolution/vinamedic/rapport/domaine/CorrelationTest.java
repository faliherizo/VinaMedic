package ca.vinaitsolution.vinamedic.rapport.domaine;

import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.Correlation;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.Granularite;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PointCorrelation;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Corrélations (VM-16, ADR 0056) : coefficient de Pearson sur les points complets, tranches de période par mois ou trimestre. */
class CorrelationTest {

    private static List<PointCorrelation> points(double... valeurs) {
        return java.util.stream.IntStream.range(0, valeurs.length / 2)
                .mapToObj(rang -> new PointCorrelation(valeurs[2 * rang], valeurs[2 * rang + 1])).toList();
    }

    @Test
    void doitRendreUneCorrelationParfaitementPositive() {
        // Act
        Correlation correlation = Correlation.de(points(1, 10, 2, 20, 3, 30));

        // Assert
        assertThat(correlation).isEqualTo(new Correlation(Optional.of(new BigDecimal("1.00")), 3));
    }

    @Test
    void doitRendreUneCorrelationParfaitementNegative() {
        // Act
        Correlation correlation = Correlation.de(points(1, 30, 2, 20, 3, 10, 4, 0));

        // Assert
        assertThat(correlation.coefficient()).contains(new BigDecimal("-1.00"));
    }

    @Test
    void doitArrondirLeCoefficientADeuxDecimales() {
        // Act
        Correlation correlation = Correlation.de(points(1, 2, 2, 1, 3, 4, 4, 3));

        // Assert
        assertThat(correlation.coefficient()).contains(new BigDecimal("0.60"));
        assertThat(correlation.points()).isEqualTo(4);
    }

    @Test
    void doitTaireLeCoefficientSousTroisPoints() {
        // Act
        Correlation correlation = Correlation.de(points(1, 10, 2, 20));

        // Assert
        assertThat(correlation).isEqualTo(new Correlation(Optional.empty(), 2));
    }

    @Test
    void doitTaireLeCoefficientQuandLaConsommationNeVariePas() {
        // Act
        Correlation correlation = Correlation.de(points(5, 10, 5, 20, 5, 30));

        // Assert
        assertThat(correlation.coefficient()).isEmpty();
    }

    @Test
    void doitTaireLeCoefficientQuandLaMesureCompareeNeVariePas() {
        // Act
        Correlation correlation = Correlation.de(points(1, 7, 2, 7, 3, 7));

        // Assert
        assertThat(correlation).isEqualTo(new Correlation(Optional.empty(), 3));
    }

    @Test
    void doitExigerLeCoefficientMemeAbsent() {
        // Act & Assert
        assertThatThrownBy(() -> new Correlation(null, 0)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitDecouperUnePeriodeEnMoisBornesParLaPeriode() {
        // Arrange
        PeriodeRapport periode = new PeriodeRapport(LocalDate.parse("2026-01-15"), LocalDate.parse("2026-03-10"));

        // Act
        List<PeriodeRapport> tranches = periode.tranches(Granularite.MOIS);

        // Assert
        assertThat(tranches).containsExactly(new PeriodeRapport(LocalDate.parse("2026-01-15"), LocalDate.parse("2026-01-31")),
                new PeriodeRapport(LocalDate.parse("2026-02-01"), LocalDate.parse("2026-02-28")),
                new PeriodeRapport(LocalDate.parse("2026-03-01"), LocalDate.parse("2026-03-10")));
    }

    @Test
    void doitDecouperUnePeriodeEnTrimestresCivils() {
        // Arrange
        PeriodeRapport periode = new PeriodeRapport(LocalDate.parse("2026-02-01"), LocalDate.parse("2026-12-31"));

        // Act
        List<PeriodeRapport> tranches = periode.tranches(Granularite.TRIMESTRE);

        // Assert
        assertThat(tranches).extracting(PeriodeRapport::au).containsExactly(LocalDate.parse("2026-03-31"), LocalDate.parse("2026-06-30"),
                LocalDate.parse("2026-09-30"), LocalDate.parse("2026-12-31"));
    }

    @Test
    void doitRendreUneTranchePourUnJour() {
        // Act
        List<PeriodeRapport> tranches = new PeriodeRapport(LocalDate.parse("2026-06-15"), LocalDate.parse("2026-06-15"))
                .tranches(Granularite.TRIMESTRE);

        // Assert
        assertThat(tranches).hasSize(1);
    }

    @ParameterizedTest
    @CsvSource({"MOIS,2026-04-10,2026-04", "TRIMESTRE,2026-04-10,2026-T2", "TRIMESTRE,2026-12-01,2026-T4"})
    void doitLibellerUneTrancheDeFaconNeutre(Granularite granularite, LocalDate debut, String libelle) {
        // Act
        String rendu = granularite.libelle(debut);

        // Assert
        assertThat(rendu).isEqualTo(libelle);
    }

    @Test
    void doitConnaitreLeTypeDesCorrelations() {
        // Act
        TypeRapport type = TypeRapport.lire("CORRELATION");

        // Assert
        assertThat(type).isEqualTo(TypeRapport.CORRELATION);
    }

    @Test
    void doitApparierLaConsommationDeLaPeriodePrecedenteALaMesureCourante() {
        // Arrange
        List<Optional<Double>> consommations = List.of(Optional.of(10.0), Optional.of(20.0), Optional.empty(), Optional.of(40.0));
        List<Optional<Double>> mesures = List.of(Optional.of(1.0), Optional.of(2.0), Optional.of(3.0), Optional.empty());

        // Act
        List<PointCorrelation> points = PointCorrelation.decales(consommations, mesures);

        // Assert
        assertThat(points).containsExactly(new PointCorrelation(10.0, 2.0), new PointCorrelation(20.0, 3.0));
    }

    @Test
    void doitRefuserDesSeriesDeLongueursDifferentes() {
        // Arrange
        List<Optional<Double>> une = List.of(Optional.of(1.0));

        // Act & Assert
        assertThatThrownBy(() -> PointCorrelation.decales(une, List.of())).isInstanceOf(IllegalArgumentException.class);
    }
}
