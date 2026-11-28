package ca.vinaitsolution.vinamedic.commun.infrastructure.config;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * VM-02b, ADR 0044 : hors des profils local et perf, liste blanche de contextes Liquibase (production, test) ; ni démonstration (mot
 * de passe public), ni contexte vide (= tous), ni expression qui sélectionnerait la démonstration sans la nommer.
 */
class ConfigurationGardeDemarrageTest {

    private static MockEnvironment environnement(String profils, String contextes) {
        MockEnvironment environnement = new MockEnvironment();
        environnement.setActiveProfiles(profils.isBlank() ? new String[0] : profils.split(" "));
        return contextes == null ? environnement : environnement.withProperty(ConfigurationGardeDemarrage.CONTEXTES, contextes);
    }

    @ParameterizedTest(name = "profils « {0} », contextes « {1} »")
    @CsvSource(value = {"'', demo", "'', 'production,Demo'", "test, ''", "'', NUL", "'', volume", "'', '!production'",
        "'', 'production or demo'", "'', 'production and !test'", "'', '(production)'", "'', 'production,'", "prod, Production"},
            nullValues = "NUL")
    void doitRefuserToutContexteHorsDeLaListeBlanche(String profils, String contextes) {
        // Arrange
        MockEnvironment production = environnement(profils, contextes);

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> ConfigurationGardeDemarrage.verifier(production))
                .withMessageContaining("production, test");
    }

    @ParameterizedTest(name = "profils « {0} », contextes « {1} »")
    @CsvSource({"'', production", "test, test", "'', ' production , test '", "local, demo", "local perf, 'demo,volume'"})
    void doitAdmettreLaListeBlancheOuLaDemonstrationEnDeveloppement(String profils, String contextes) {
        // Arrange
        MockEnvironment admis = environnement(profils, contextes);

        // Act & Assert
        assertThatNoException().isThrownBy(() -> ConfigurationGardeDemarrage.verifier(admis));
    }
}
