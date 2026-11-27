package ca.vinaitsolution.vinamedic.integration.domaine;

import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ContexteCliniqueTransmis;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Contexte clinique transmis (ST-16 a) : un seul champ renseigné suffit à le rendre non vide. */
class ContexteCliniqueTransmisTest {

    static Stream<Arguments> contextesPartiels() {
        return Stream.of(
                Arguments.of("médecin", new ContexteCliniqueTransmis(Optional.of(new ContexteCliniqueTransmis.Medecin("M-1", "Tremblay")),
                        Optional.empty(), Optional.empty(), Optional.empty())),
                Arguments.of("spécialité", new ContexteCliniqueTransmis(Optional.empty(), Optional.of("MED"), Optional.empty(),
                        Optional.empty())),
                Arguments.of("raison", new ContexteCliniqueTransmis(Optional.empty(), Optional.empty(), Optional.of("CHIR"),
                        Optional.empty())),
                Arguments.of("diagnostic", new ContexteCliniqueTransmis(Optional.empty(), Optional.empty(), Optional.empty(),
                        Optional.of(new ContexteCliniqueTransmis.Diagnostic("A41.9", "Sepsis", "CIM-10-CA")))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("contextesPartiels")
    void unSeulChampRenseigneRendLeContexteNonVide(String champ, ContexteCliniqueTransmis contexte) {
        // Arrange (contexte fourni)

        // Act
        boolean estVide = contexte.estVide();

        // Assert
        assertThat(estVide).isFalse();
    }

    @Test
    void leContexteSansChampEstVide() {
        // Arrange
        ContexteCliniqueTransmis contexte = ContexteCliniqueTransmis.VIDE;

        // Act
        boolean estVide = contexte.estVide();

        // Assert
        assertThat(estVide).isTrue();
    }
}
