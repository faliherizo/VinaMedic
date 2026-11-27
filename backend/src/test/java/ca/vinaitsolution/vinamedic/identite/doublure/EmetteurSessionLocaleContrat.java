package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinamedic.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat de l'émetteur des sessions locales, exécuté contre la doublure et contre l'émetteur RS256 (LSP) : échéance = durée demandée
 * (délai d'inactivité du tenant) bornée par la durée maximale de {@value #HEURES_MAXIMALES} h ; jeton propre à chaque génération.
 */
public interface EmetteurSessionLocaleContrat {

    Instant MAINTENANT = Instant.parse("2026-11-27T15:00:00Z");
    int HEURES_MAXIMALES = 8;
    LocataireId TENANT = new LocataireId(UUID.fromString("0f3c2b1a-0000-4000-8000-0000000002a1"));

    /** Émetteur réglé sur {@link #MAINTENANT} et une durée maximale de {@value #HEURES_MAXIMALES} heures. */
    EmetteurSessionLocale emetteur();

    @Test
    default void doitExpirerAuBoutDeLaDureeDemandee() {
        // Act
        SessionLocaleVue session = emetteur().emettre(TENANT, new SujetUtilisateur("jtremblay"), 1, Duration.ofMinutes(30));

        // Assert
        assertThat(session.expireLe()).isEqualTo(MAINTENANT.plus(Duration.ofMinutes(30)));
        assertThat(session.jeton()).isNotBlank();
    }

    @Test
    default void doitBornerLaDureeParLaDureeMaximale() {
        // Act
        SessionLocaleVue session = emetteur().emettre(TENANT, new SujetUtilisateur("jtremblay"), 1, Duration.ofHours(24));

        // Assert
        assertThat(session.expireLe()).isEqualTo(MAINTENANT.plus(Duration.ofHours(HEURES_MAXIMALES)));
    }

    @Test
    default void doitEmettreUnJetonPropreAChaqueGeneration() {
        // Act
        SessionLocaleVue premiere = emetteur().emettre(TENANT, new SujetUtilisateur("jtremblay"), 1, Duration.ofMinutes(30));

        // Assert
        assertThat(emetteur().emettre(TENANT, new SujetUtilisateur("jtremblay"), 2, Duration.ofMinutes(30)).jeton())
                .isNotEqualTo(premiere.jeton());
    }
}
