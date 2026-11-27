package ca.vinaitsolution.vinamedic.parcours.domaine;

import ca.vinaitsolution.vinamedic.parcours.domaine.service.TauxReadmission;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.DelaiReadmission;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Délai et taux de réadmission (ST-18, A.4.11, H-2 et H-3). */
class ReadmissionDomaineTest {

    @Test
    void doitRetenirTrenteJoursQuandLeDelaiNEstPasPrecise() {
        // Act
        DelaiReadmission delai = DelaiReadmission.ouDefaut(null);

        // Assert
        assertThat(delai.jours()).isEqualTo(30);
    }

    @ParameterizedTest(name = "{0} jours : valide = {1}")
    @CsvSource({"0, false", "1, true", "30, true", "365, true", "366, false", "-7, false"})
    void doitBornerLeDelaiDeUnAQuatreCentSoixanteCinqJours(int jours, boolean attendu) {
        // Arrange
        DelaiReadmission delai = DelaiReadmission.ouDefaut(jours);

        // Act
        boolean estValide = delai.estValide();

        // Assert
        assertThat(estValide).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "{1} sur {0} séjours : {2} %")
    @CsvSource({"2, 1, 50.00", "3, 1, 33.33", "3, 2, 66.67", "4, 0, 0.00", "1, 1, 100.00"})
    void doitCalculerLePourcentageADeuxDecimales(long index, long readmissions, String attendu) {
        // Act
        Optional<BigDecimal> taux = TauxReadmission.pourcentage(index, readmissions);

        // Assert
        assertThat(taux).contains(new BigDecimal(attendu));
    }

    @Test
    void doitLaisserLeTauxAbsentSansSejourIndex() {
        // Act
        Optional<BigDecimal> taux = TauxReadmission.pourcentage(0, 0);

        // Assert
        assertThat(taux).isEmpty();
    }
}
