package ca.vinaitsolution.vinamedic.decision.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Planification du dépistage (VM-10, ADR 0048) : passage quotidien (actif ou non, expression cron dans le fuseau de la plateforme,
 * 00 h 15 par défaut) et consommation de la boîte du dépistage ({@code boite}).
 */
@ConfigurationProperties("vinamedic.decision")
public record ProprietesDecision(boolean passageActif, String cron, Boite boite) {

    public ProprietesDecision {
        cron = cron == null || cron.isBlank() ? "0 15 0 * * *" : cron;
        boite = boite == null ? Boite.PAR_DEFAUT : boite;
    }

    /**
     * Consommation de la boîte : active ou non, intervalle entre deux passages (5 s), taille d'un lot par tenant (100), essais avant
     * signalement (5), délai avant un nouvel essai multiplié par le rang de l'essai (1 min), durée d'une réservation (2 min).
     */
    public record Boite(boolean active, Duration intervalle, int lot, int essaisMaximum, Duration delaiReessai, Duration reservation) {

        public static final Boite PAR_DEFAUT = new Boite(false, null, 0, 0, null, null);

        public Boite {
            intervalle = intervalle == null ? Duration.ofSeconds(5) : intervalle;
            lot = lot <= 0 ? 100 : lot;
            essaisMaximum = essaisMaximum <= 0 ? 5 : essaisMaximum;
            delaiReessai = delaiReessai == null ? Duration.ofMinutes(1) : delaiReessai;
            reservation = reservation == null ? Duration.ofMinutes(2) : reservation;
        }
    }
}
