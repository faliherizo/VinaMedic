package ca.vinaitsolution.vinamedic.consommation.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.domaine.entite.ConversionUnite;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.CodeUnite;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.ConversionUniteId;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.TableConversions;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Conversion d'unités définie par le tenant (CA-10). */
class ConversionUniteTest {

    private static final ConversionUniteId ID = new ConversionUniteId(UUID.fromString("00000000-0000-4000-8000-0000000000c1"));
    private static final LocataireId TENANT = new LocataireId(UUID.fromString("00000000-0000-4000-8000-0000000000d1"));
    private static final Instant LE = Instant.parse("2026-11-28T12:00:00Z");
    private static final ConversionUnite.Definition MG_VERS_G = new ConversionUnite.Definition(new CodeUnite("MG"),
            new CodeUnite("G"), new FacteurConversion(new BigDecimal("0.001")));

    @Test
    void doitConserverSaDefinition() {
        // Act
        ConversionUnite conversion = new ConversionUnite(ID, TENANT, MG_VERS_G, LE);

        // Assert
        assertThat(conversion.id()).isEqualTo(ID);
        assertThat(conversion.locataire()).isEqualTo(TENANT);
        assertThat(conversion.definition()).isEqualTo(MG_VERS_G);
        assertThat(conversion.definieLe()).isEqualTo(LE);
    }

    @Test
    void doitSeLireCommeUneConversionDuCalcul() {
        // Arrange
        ConversionUnite conversion = new ConversionUnite(ID, TENANT, MG_VERS_G, LE);

        // Act
        TableConversions.Conversion lue = conversion.enConversion();

        // Assert
        assertThat(lue).isEqualTo(new TableConversions.Conversion("MG", "G", new BigDecimal("0.001")));
    }

    @Test
    void doitRefuserDeuxUnitesIdentiques() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ConversionUnite.Definition(new CodeUnite("G"),
                new CodeUnite("G"), new FacteurConversion(BigDecimal.ONE))).extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("uniteCible", "consommation.conversion.unites-identiques")));
    }

    @Test
    void doitExigerSonIdentifiant() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ConversionUnite(null, TENANT, MG_VERS_G, LE));
    }

    @Test
    void doitExigerSonIdentifiantDeConversion() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ConversionUniteId(null));
    }
}
