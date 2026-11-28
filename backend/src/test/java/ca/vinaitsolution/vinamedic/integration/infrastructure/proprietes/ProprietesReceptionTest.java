package ca.vinaitsolution.vinamedic.integration.infrastructure.proprietes;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Attente du verrou d'une trace MSH-10 (VM-04b, R1) : 2 s par défaut, bornée à [100 ms, 30 s] pour ne jamais immobiliser le pool. */
class ProprietesReceptionTest {

    @Test
    void doitAttendreDeuxSecondesParDefaut() {
        // Act
        ProprietesReception proprietes = new ProprietesReception(null);

        // Assert
        assertThat(proprietes.attenteVerrouMaximale()).isEqualTo(Duration.ofSeconds(2));
    }

    @ParameterizedTest
    @ValueSource(longs = {100, 30_000})
    void doitAdmettreLesBornesIncluses(long millisecondes) {
        // Act
        ProprietesReception proprietes = new ProprietesReception(Duration.ofMillis(millisecondes));

        // Assert
        assertThat(proprietes.attenteVerrouMaximale()).isEqualTo(Duration.ofMillis(millisecondes));
    }

    @ParameterizedTest
    @ValueSource(longs = {99, 30_001})
    void doitRefuserUneAttenteHorsBornes(long millisecondes) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesReception(Duration.ofMillis(millisecondes)))
                .withMessageContaining("entre 100 ms et 30 s");
    }
}
