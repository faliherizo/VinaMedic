package ca.vinaitsolution.vinamedic.consommation.domaine;

import ca.vinaitsolution.vinamedic.consommation.domaine.service.ValorisationDdd;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Molecule;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.MotifNonCalculable;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.TableConversions;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Valorisation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;

import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.CONVERSIONS;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.P1;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.ddd;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.dose;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.molecule;
import static org.assertj.core.api.Assertions.assertThat;

/** Nombre de DDD d'une administration (EF-08, ADR 0047) : DDD de la voie en vigueur au jour, unité convertie. */
class ValorisationDddTest {

    private static final Molecule AMOX = molecule("AMOX", "J01CA04", ddd("PO 1 G 2020-01-01", "PO 1.5 G 2026-07-06",
            "IV 3 G 2020-01-01", "IM 500 MG 2020-01-01"));

    @ParameterizedTest
    @CsvSource({"2026-07-05T23:59, AMOX 1 G PO, 1", "2026-07-06T00:00, AMOX 1 G PO, 0.6666666666666666666666666666666667",
        "2026-07-06T09:00, AMOX 500 MG PO, 0.3333333333333333333333333333333333", "2026-07-06T09:00, AMOX 1 G IM, 2",
        "2026-07-06T09:00, AMOX 2 G IV, 0.6666666666666666666666666666666667", "2026-07-06T09:00, AMOX 4.5 G IV, 1.5"})
    void doitDiviserLaQuantiteConvertieParLaDddEnVigueurAuJour(String instant, String produit, String attendu) {
        // Act
        Valorisation valorisation = ValorisationDdd.valoriser(dose(P1, instant, produit), AMOX, CONVERSIONS);

        // Assert
        assertThat(valorisation.nombre()).hasValueSatisfying(nombre -> assertThat(nombre).isEqualByComparingTo(attendu));
        assertThat(valorisation.motif()).isEmpty();
    }

    @Test
    void doitDiviserAvecTrenteQuatreChiffresSignificatifs() {
        // Arrange
        Molecule pip = molecule("PIP-TAZO", "J01CR05", ddd("IV 14 G 2020-01-01"));

        // Act
        Valorisation valorisation = ValorisationDdd.valoriser(dose(P1, "2026-07-01T08:00", "PIP-TAZO 4 G IV"), pip, CONVERSIONS);

        // Assert
        assertThat(valorisation.nombre()).contains(new BigDecimal("0.2857142857142857142857142857142857"));
    }

    @ParameterizedTest
    @CsvSource({"2026-07-01T08:00, AMOX 1 G SC", "2019-12-31T08:00, AMOX 1 G PO"})
    void doitSignalerUneDddAbsentePourLaVoieAuJour(String instant, String produit) {
        // Act
        Valorisation valorisation = ValorisationDdd.valoriser(dose(P1, instant, produit), AMOX, CONVERSIONS);

        // Assert
        assertThat(valorisation).isEqualTo(Valorisation.sans(MotifNonCalculable.DDD_ABSENTE));
    }

    @Test
    void doitSignalerUneMoleculeSansDdd() {
        // Arrange
        Molecule fosfo = molecule("FOSFO", "J01XX01", List.of());

        // Act
        Valorisation valorisation = ValorisationDdd.valoriser(dose(P1, "2026-07-07T10:00", "FOSFO 4 G IV"), fosfo, CONVERSIONS);

        // Assert
        assertThat(valorisation).isEqualTo(Valorisation.sans(MotifNonCalculable.DDD_ABSENTE));
    }

    @Test
    void doitSignalerUneUniteSansConversionVersCelleDeLaDdd() {
        // Act
        Valorisation valorisation = ValorisationDdd.valoriser(dose(P1, "2026-07-07T10:00", "AMOX 100 ML PO"), AMOX,
                CONVERSIONS);

        // Assert
        assertThat(valorisation).isEqualTo(Valorisation.sans(MotifNonCalculable.UNITE_NON_CONVERTIBLE));
    }

    @Test
    void doitSignalerUneUniteNonConvertibleSansAucuneConversionDuTenant() {
        // Act
        Valorisation valorisation = ValorisationDdd.valoriser(dose(P1, "2026-07-07T10:00", "AMOX 500 MG PO"), AMOX,
                TableConversions.vide());

        // Assert
        assertThat(valorisation).isEqualTo(Valorisation.sans(MotifNonCalculable.UNITE_NON_CONVERTIBLE));
    }
}
