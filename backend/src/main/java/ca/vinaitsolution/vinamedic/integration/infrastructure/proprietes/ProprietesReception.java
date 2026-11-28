package ca.vinaitsolution.vinamedic.integration.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Objects;

/**
 * Réception des messages (VM-04b) : attente maximale du verrou d'une trace MSH-10 tenue par une réception concurrente du même
 * message. Au-delà, la réception est refusée pour un temps (la source rejoue) plutôt que d'immobiliser une connexion du pool.
 * Bornée à [100 ms, 30 s] ; 2 s par défaut.
 */
@ConfigurationProperties("vinamedic.integration.reception")
public record ProprietesReception(Duration attenteVerrouMaximale) {

    static final Duration MINIMUM = Duration.ofMillis(100);
    static final Duration MAXIMUM = Duration.ofSeconds(30);
    static final Duration PAR_DEFAUT = Duration.ofSeconds(2);

    public ProprietesReception {
        attenteVerrouMaximale = Objects.requireNonNullElse(attenteVerrouMaximale, PAR_DEFAUT);
        if (attenteVerrouMaximale.compareTo(MINIMUM) < 0 || attenteVerrouMaximale.compareTo(MAXIMUM) > 0) {
            throw new IllegalArgumentException("vinamedic.integration.reception.attente-verrou-maximale doit être entre 100 ms et 30 s");
        }
    }
}
