package ca.vinaitsolution.vinamedic.commun.infrastructure.chiffrement;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** HKDF-SHA-256 commune (VM-04b) : valeurs de référence figées, car les données chiffrées et les empreintes en dépendent. */
class DerivationClesTest {

    private static final UUID TENANT = UUID.fromString("0f3c2b1a-0000-4000-8000-00000000d3a0");

    @Test
    void doitRendreLesSeizeOctetsDUnUuidPoidsFortsDAbord() {
        // Act
        byte[] octets = DerivationCles.octets(TENANT);

        // Assert
        assertThat(HexFormat.of().formatHex(octets)).isEqualTo("0f3c2b1a00004000800000000000d3a0");
    }

    @Test
    void doitCalculerLeHmacSha256DeReferenceDeLaRfc4231() {
        // Arrange
        byte[] cle = new byte[20];
        Arrays.fill(cle, (byte) 0x0b);

        // Act
        byte[] hmac = DerivationCles.hmac(cle, "Hi There".getBytes(StandardCharsets.US_ASCII));

        // Assert
        assertThat(HexFormat.of().formatHex(hmac))
                .isEqualTo("b0344c61d8db38535ca8afceaf0bf12b881dc200c9833da726e9376c2e32cff7");
    }

    @Test
    void doitDeriverDesClesDistinctesParContexteEtParTenant() {
        // Arrange
        byte[] maitresse = new byte[32];

        // Act
        byte[] identifiants = DerivationCles.deriver(maitresse, TENANT, "identifiants");

        // Assert
        assertThat(identifiants).hasSize(32)
                .isNotEqualTo(DerivationCles.deriver(maitresse, TENANT, "quarantaine"))
                .isNotEqualTo(DerivationCles.deriver(maitresse, UUID.randomUUID(), "identifiants"));
    }

    @Test
    void doitSignalerUnAlgorithmeIndisponibleCommeUnePanneDeConfiguration() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> DerivationCles.hmac("HmacInexistant", new byte[32], new byte[0]))
                .withMessage("HMAC-SHA-256 indisponible");
    }
}
