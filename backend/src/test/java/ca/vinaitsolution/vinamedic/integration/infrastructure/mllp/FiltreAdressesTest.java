package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Adresses autorisées d'un écouteur (ST-15 règle 3) : blocs CIDR IPv4 et IPv6, adresses seules, refus d'une notation invalide. */
class FiltreAdressesTest {

    @ParameterizedTest(name = "{0} admet {1} : {2}")
    @CsvSource({"10.0.0.0/8, 10.20.30.40, true", "10.0.0.0/8, 11.0.0.1, false", "192.168.1.0/25, 192.168.1.127, true",
        "192.168.1.0/25, 192.168.1.128, false", "172.16.5.4, 172.16.5.4, true", "172.16.5.4, 172.16.5.5, false", "0.0.0.0/0, 8.8.8.8, true",
        "fd00::/8, fd12::1, true", "fd00::/8, fe80::1, false", "10.0.0.0/8, ::1, false", "::1, 127.0.0.1, false"})
    void doitAdmettreSelonLeBloc(String bloc, String adresse, boolean attendu) throws UnknownHostException {
        // Arrange
        FiltreAdresses filtre = FiltreAdresses.de(List.of(bloc));

        // Act
        boolean admis = filtre.admet(InetAddress.getByName(adresse));

        // Assert
        assertThat(admis).isEqualTo(attendu);
    }

    @Test
    void doitToutAdmettreSansListe() throws UnknownHostException {
        // Arrange
        FiltreAdresses filtre = FiltreAdresses.de(List.of());

        // Act
        boolean admis = filtre.admet(InetAddress.getByName("203.0.113.9"));

        // Assert
        assertThat(admis).isTrue();
    }

    @ParameterizedTest(name = "« {0} »")
    @ValueSource(strings = {"hote.exemple.ca", "10.0.0.0/33", "10.0.0.0/abc", "fd00::/129", "10.0.0.0/1234", "1.2.3.4.5"})
    void doitRefuserUneNotationInvalide(String notation) {
        // Arrange
        List<String> notations = List.of(notation);

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> FiltreAdresses.de(notations)).withMessageContaining(notation);
    }
}
