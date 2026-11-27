package ca.vinaitsolution.vinamedic.retention.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Purge planifiée (MT-08 b) : active ou non, et sa cadence (une heure par défaut). */
@ConfigurationProperties("vinamedic.retention")
public record ProprietesRetention(boolean purgeActive, Duration intervalle) {

    public ProprietesRetention {
        intervalle = intervalle == null ? Duration.ofHours(1) : intervalle;
    }
}
