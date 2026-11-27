package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import org.junit.jupiter.api.Test;

import java.io.Closeable;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Outils du transport MLLP : fermeture silencieuse en fin de vie, empreinte de MSH-10 pour le journal (ST-15 règle 8). */
class OutilsMllpTest {

    @Test
    void doitIgnorerUnEchecDeFermeture() {
        // Arrange
        AtomicBoolean tentee = new AtomicBoolean();
        Closeable defaillante = () -> {
            tentee.set(true);
            throw new IOException("déjà fermé");
        };

        // Act
        Fermeture.silencieuse(defaillante);

        // Assert
        assertThat(tentee).isTrue();
    }

    @Test
    void doitHacherLeControleSansLeDevoiler() {
        // Act
        String empreinte = EmpreinteControle.SHA_256.de("MSG-0001");

        // Assert
        assertThat(empreinte).hasSize(16).matches("[0-9a-f]{16}").doesNotContain("MSG");
        assertThat(EmpreinteControle.SHA_256.de("MSG-0001")).isEqualTo(empreinte);
    }

    @Test
    void doitSignalerUnAlgorithmeIndisponible() {
        // Arrange
        EmpreinteControle inconnue = new EmpreinteControle("SHA-0");

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> inconnue.de("MSG-0001")).withMessageContaining("SHA-0");
    }
}
