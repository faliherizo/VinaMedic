package ca.vinaitsolution.vinamedic.commun.infrastructure.demarrage;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

/** VM-02b : aucune donnée de démonstration (mot de passe public) hors des profils local et perf, contexte vide compris (= tous). */
class GardeDonneesDemonstrationTest {

    private static MockEnvironment environnement(String profils, String contextes) {
        MockEnvironment environnement = new MockEnvironment();
        environnement.setActiveProfiles(profils.isBlank() ? new String[0] : profils.split(" "));
        return contextes == null ? environnement : environnement.withProperty(GardeDonneesDemonstration.CONTEXTES, contextes);
    }

    @ParameterizedTest(name = "profils « {0} », contextes « {1} »")
    @CsvSource(value = {"'', demo", "'', 'production,Demo'", "test, ''", "'', NUL"}, nullValues = "NUL")
    void doitRefuserLaDemonstrationHorsDuDeveloppement(String profils, String contextes) {
        // Arrange
        MockEnvironment production = environnement(profils, contextes);

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> GardeDonneesDemonstration.verifier(production));
    }

    @ParameterizedTest(name = "profils « {0} », contextes « {1} »")
    @CsvSource({"'', production", "test, test", "local, demo", "local perf, 'demo,volume'"})
    void doitAdmettreLeSchemaSeulOuLaDemonstrationEnDeveloppement(String profils, String contextes) {
        // Arrange
        MockEnvironment admis = environnement(profils, contextes);

        // Act & Assert
        assertThatNoException().isThrownBy(() -> GardeDonneesDemonstration.verifier(admis));
    }
}
