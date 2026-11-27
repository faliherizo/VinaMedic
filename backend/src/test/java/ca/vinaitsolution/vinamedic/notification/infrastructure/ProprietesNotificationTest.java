package ca.vinaitsolution.vinamedic.notification.infrastructure;

import ca.vinaitsolution.vinamedic.notification.infrastructure.proprietes.ProprietesNotification;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/** Propriétés des notifications : valeurs absentes neutres, barres obliques finales retirées de l'adresse de l'application. */
class ProprietesNotificationTest {

    @Test
    void doitNormaliserLesValeursAbsentes() {
        // Act
        ProprietesNotification proprietes = new ProprietesNotification(null, null, false, null);

        // Assert
        assertThat(proprietes).isEqualTo(new ProprietesNotification("", "", false, Duration.ofMinutes(1)));
    }

    @Test
    void doitRetirerLesBarresObliquesFinales() {
        // Act
        ProprietesNotification proprietes = new ProprietesNotification(" https://vinamedic.exemple.test// ", " vinamedic@exemple.ca ", true,
                Duration.ofSeconds(30));

        // Assert
        assertThat(proprietes.adresseApplication()).isEqualTo("https://vinamedic.exemple.test");
        assertThat(proprietes.expediteur()).isEqualTo("vinamedic@exemple.ca");
    }
}
