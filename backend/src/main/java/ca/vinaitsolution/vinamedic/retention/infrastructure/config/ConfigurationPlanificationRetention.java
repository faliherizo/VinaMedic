package ca.vinaitsolution.vinamedic.retention.infrastructure.config;

import ca.vinaitsolution.vinamedic.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinamedic.retention.application.commande.gestionnaire.PurgerGestionnaire;
import ca.vinaitsolution.vinamedic.retention.infrastructure.planification.adaptateur.PurgePlanifieeAdaptateur;
import ca.vinaitsolution.vinamedic.retention.infrastructure.proprietes.ProprietesRetention;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Purge planifiée à la cadence {@code vinamedic.retention.intervalle} ; coupée par {@code purge-active: false}. */
@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("vinamedic.retention.purge-active")
public class ConfigurationPlanificationRetention implements SchedulingConfigurer {

    private final PurgePlanifieeAdaptateur purge;
    private final ProprietesRetention proprietes;

    public ConfigurationPlanificationRetention(RepertoireLocatairesActifs locataires, PurgerGestionnaire purge,
                                               PlatformTransactionManager transactions, ProprietesRetention proprietes) {
        this.purge = new PurgePlanifieeAdaptateur(locataires, purge, new TransactionTemplate(transactions));
        this.proprietes = proprietes;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registre) {
        registre.addFixedDelayTask(purge::purger, proprietes.intervalle());
    }

    @Bean
    public PurgePlanifieeAdaptateur purgePlanifiee() {
        return purge;
    }
}
