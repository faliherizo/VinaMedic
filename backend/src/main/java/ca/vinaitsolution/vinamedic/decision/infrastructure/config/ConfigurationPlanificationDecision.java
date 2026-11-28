package ca.vinaitsolution.vinamedic.decision.infrastructure.config;

import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.PassageQuotidienAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.proprietes.ProprietesDecision;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.scheduling.support.CronTrigger;

import java.time.ZoneId;

/**
 * Passage quotidien du dépistage selon {@code vinamedic.decision.cron}, dans le fuseau de la plateforme (celui de l'horloge) ;
 * coupé par {@code vinamedic.decision.passage-actif: false} (les essais le déclenchent eux-mêmes).
 */
@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("vinamedic.decision.passage-actif")
public class ConfigurationPlanificationDecision implements SchedulingConfigurer {

    private final PassageQuotidienAdaptateur passage;
    private final ProprietesDecision proprietes;
    private final ZoneId fuseau;

    public ConfigurationPlanificationDecision(PassageQuotidienAdaptateur passage, ProprietesDecision proprietes,
                                              @Value("${vinamedic.fuseau-horaire}") ZoneId fuseau) {
        this.passage = passage;
        this.proprietes = proprietes;
        this.fuseau = fuseau;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registre) {
        registre.addTriggerTask(passage::passer, new CronTrigger(proprietes.cron(), fuseau));
    }
}
