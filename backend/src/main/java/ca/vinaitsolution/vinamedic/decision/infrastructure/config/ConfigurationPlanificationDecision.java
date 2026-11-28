package ca.vinaitsolution.vinamedic.decision.infrastructure.config;

import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.ConsommationBoiteAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.PassageQuotidienAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.proprietes.ProprietesDecision;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.CronTrigger;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledFuture;

/**
 * Planification du dépistage sur un exécuteur dédié (deux fils {@code decision-}, volontairement hors du contexte : il n'est pas
 * le planificateur des autres modules) : un dépistage lent ne retarde jamais les autres tâches planifiées, ni l'inverse. Passage
 * quotidien selon {@code vinamedic.decision.cron}, dans le fuseau de la plateforme ({@code vinamedic.fuseau-horaire}, le même pour
 * tous les tenants : ADR 0048) ; consommation de la boîte à {@code vinamedic.decision.boite.intervalle}. Chacun est coupé par sa
 * propriété (les essais les déclenchent eux-mêmes).
 */
@Configuration
public class ConfigurationPlanificationDecision implements SmartInitializingSingleton, DisposableBean {

    static final String PREFIXE_FILS = "decision-";

    private final PassageQuotidienAdaptateur passage;
    private final ConsommationBoiteAdaptateur consommation;
    private final ProprietesDecision proprietes;
    private final ZoneId fuseau;
    private final ThreadPoolTaskScheduler planificateur = new ThreadPoolTaskScheduler();
    private final List<ScheduledFuture<?>> taches = new ArrayList<>();

    public ConfigurationPlanificationDecision(PassageQuotidienAdaptateur passage, ConsommationBoiteAdaptateur consommation,
                                              ProprietesDecision proprietes, @Value("${vinamedic.fuseau-horaire}") ZoneId fuseau) {
        this.passage = passage;
        this.consommation = consommation;
        this.proprietes = proprietes;
        this.fuseau = fuseau;
        planificateur.setPoolSize(2);
        planificateur.setThreadNamePrefix(PREFIXE_FILS);
    }

    @Override
    public void afterSingletonsInstantiated() {
        planificateur.initialize();
        if (proprietes.passageActif()) {
            taches.add(planificateur.schedule(passage::passer, new CronTrigger(proprietes.cron(), fuseau)));
        }
        if (proprietes.boite().active()) {
            taches.add(planificateur.scheduleWithFixedDelay(consommation::consommer, proprietes.boite().intervalle()));
        }
    }

    @Override
    public void destroy() {
        planificateur.shutdown();
    }

    /** Tâches planifiées sur l'exécuteur du dépistage (passage quotidien, consommation de la boîte). */
    public int tachesPlanifiees() {
        return taches.size();
    }
}
