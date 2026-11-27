package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/** Jeu de caractères d'un message (ST-15 H-5) : MSH-18 reconnu, sinon celui de l'écouteur. */
class CodageMessageTest {

    private static final String MSH = "MSH|^~\\&|APP|ETAB|VinaMedic|SQO|20261102||ADT^A01|C-1|P|2.5||||||";

    @ParameterizedTest(name = "« {0} » : {1}")
    @CsvSource(delimiter = ';', value = {MSH + "UNICODE UTF-8;UTF-8", MSH + "8859/1;ISO-8859-1", MSH + "UNICODE UTF-8^X;UTF-8",
        MSH + "ASCII;US-ASCII", "MSH|^~\\&|APP|ETAB;US-ASCII", "PID|1;US-ASCII"})
    void doitChoisirLeJeuDuMessageOuCeluiDeLEcouteur(String message, String attendu) {
        // Arrange
        byte[] octets = message.getBytes(StandardCharsets.ISO_8859_1);

        // Act
        Charset jeu = CodageMessage.jeu(octets, StandardCharsets.US_ASCII);

        // Assert
        assertThat(jeu).isEqualTo(Charset.forName(attendu));
    }
}
