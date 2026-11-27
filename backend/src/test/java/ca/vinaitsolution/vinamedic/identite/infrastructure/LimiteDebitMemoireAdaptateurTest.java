package ca.vinaitsolution.vinamedic.identite.infrastructure;

import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CleDebit;
import ca.vinaitsolution.vinamedic.identite.infrastructure.debit.adaptateur.LimiteDebitMemoireAdaptateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.debit.adaptateur.LimiteDebitMemoireAdaptateur.Quota;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Fenêtre glissante par clé (API4:2023) : quota par portée, délai avant reprise, oubli des clés inactives, horloge injectée. */
class LimiteDebitMemoireAdaptateurTest {

    private static final CleDebit ORIGINE = new CleDebit(CleDebit.Portee.ORIGINE, "203.0.113.7");

    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-11-27T15:00:00Z"));
    private final LimiteDebitMemoireAdaptateur limite = new LimiteDebitMemoireAdaptateur(Map.of(
            CleDebit.Portee.ORIGINE, new Quota(2, Duration.ofMinutes(1)),
            CleDebit.Portee.ORGANISATION, new Quota(5, Duration.ofMinutes(1)),
            CleDebit.Portee.LIENS_DU_COMPTE, new Quota(1, Duration.ofHours(1))), horloge);

    @Test
    void doitRefuserAuDelaDuQuotaEnAnnoncantLaReprise() {
        // Arrange
        limite.consommer(ORIGINE);
        horloge.avancer(Duration.ofSeconds(20));
        limite.consommer(ORIGINE);

        // Act
        Optional<Duration> attente = limite.consommer(ORIGINE);

        // Assert
        assertThat(attente).contains(Duration.ofSeconds(40));
    }

    @Test
    void doitRendreLeQuotaQuandLaFenetreGlisse() {
        // Arrange
        limite.consommer(ORIGINE);
        limite.consommer(ORIGINE);
        horloge.avancer(Duration.ofMinutes(1));

        // Act
        Optional<Duration> attente = limite.consommer(ORIGINE);

        // Assert
        assertThat(attente).isEmpty();
    }

    @Test
    void doitCompterChaqueCleSeparement() {
        // Arrange
        limite.consommer(ORIGINE);
        limite.consommer(ORIGINE);

        // Act
        Optional<Duration> autre = limite.consommer(new CleDebit(CleDebit.Portee.ORIGINE, "198.51.100.9"));

        // Assert
        assertThat(autre).isEmpty();
    }

    private void suivreAuDelaDuMaximum() {
        for (int rang = 0; rang <= LimiteDebitMemoireAdaptateur.CLES_MAXIMUM; rang++) {
            limite.consommer(new CleDebit(CleDebit.Portee.ORGANISATION, "org-" + rang));
        }
    }

    @Test
    void doitOublierLesClesInactivesAuDelaDuMaximumSuivi() {
        // Arrange
        suivreAuDelaDuMaximum();
        horloge.avancer(Duration.ofMinutes(2));

        // Act
        Optional<Duration> attente = limite.consommer(new CleDebit(CleDebit.Portee.ORGANISATION, "org-0"));

        // Assert
        assertThat(attente).isEmpty();
        assertThat(limite.clesSuivies()).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({"0, PT1M", "2, PT0S", "2, -PT1S"})
    void doitRefuserUnQuotaInvalide(int maximum, Duration fenetre) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Quota(maximum, fenetre));
    }

    @Test
    void doitMasquerLaValeurDeLaCle() {
        // Act
        String texte = ORIGINE.toString();

        // Assert
        assertThat(texte).doesNotContain("203.0.113.7");
    }
}
