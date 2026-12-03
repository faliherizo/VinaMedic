package ca.vinaitsolution.vinamedic.intervention.infrastructure.dossier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Réseaux permis des dépôts (VM-13c, ADR 0060) : plages CIDR IPv4 et IPv6, refus par défaut, notations illisibles refusées. */
class ReseauxPermisTest {

    private static final ReseauxPermis RESEAUX = ReseauxPermis.de(List.of(" 10.20.0.0/16 ", "", "fd12:3456::/32"));

    @ParameterizedTest(name = "{0} permise : {1}")
    @CsvSource({"10.20.0.1,true", "10.20.255.254,true", "10.21.0.1,false", "127.0.0.1,false", "fd12:3456::9,true", "fd12:3457::9,false",
            "::ffff:10.20.0.1,true"})
    void doitPermettreSeulementLesAdressesDesPlagesDeclarees(String adresse, boolean estPermise) throws UnknownHostException {
        // Arrange
        InetAddress cible = InetAddress.getByName(adresse);

        // Act
        boolean permise = RESEAUX.contient(cible);

        // Assert
        assertThat(permise).isEqualTo(estPermise);
    }

    @Test
    void doitNeRienPermettreSansPlage() throws UnknownHostException {
        // Arrange
        InetAddress boucle = InetAddress.getByName("127.0.0.1");

        // Act
        boolean permise = ReseauxPermis.de(List.of()).contient(boucle);

        // Assert
        assertThat(permise).isFalse();
    }

    @ParameterizedTest(name = "« {0} »")
    @ValueSource(strings = {"10.0.0.0", "10.0.0.0/8/1", "10.0.0.0/x", "moteur.local/24", "10.0.0.0/33", "::/129", "999.1.1.1/8"})
    void doitRefuserUneNotationIllisible(String notation) {
        // Arrange
        List<String> notations = List.of(notation);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> ReseauxPermis.de(notations));
    }
}
