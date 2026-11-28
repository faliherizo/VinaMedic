package ca.vinaitsolution.vinamedic.decision.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Passage quotidien du dépistage (VM-10, ADR 0048) : actif ou non, et son expression cron (00 h 15 par défaut). */
@ConfigurationProperties("vinamedic.decision")
public record ProprietesDecision(boolean passageActif, String cron) {

    public ProprietesDecision {
        cron = cron == null || cron.isBlank() ? "0 15 0 * * *" : cron;
    }
}
