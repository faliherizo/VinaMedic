package ca.vinaitsolution.vinamedic.intervention.infrastructure.config;

import ca.vinaitsolution.vinamedic.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DeposerNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.planification.adaptateur.DepotsPlanifiesAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesDepotsNotes;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Envoi planifié des dépôts HL7 à la cadence {@code vinamedic.notes.depots.intervalle} ; coupé par {@code envoi-actif: false}. */
@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty("vinamedic.notes.depots.envoi-actif")
public class ConfigurationPlanificationDepots implements SchedulingConfigurer {

    private final DepotsPlanifiesAdaptateur depots;
    private final ProprietesDepotsNotes proprietes;

    public ConfigurationPlanificationDepots(RepertoireLocatairesActifs locataires, DeposerNotesGestionnaire depot,
                                            PlatformTransactionManager transactions, ProprietesDepotsNotes proprietes) {
        this.depots = new DepotsPlanifiesAdaptateur(locataires, depot, new TransactionTemplate(transactions));
        this.proprietes = proprietes;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registre) {
        registre.addFixedDelayTask(depots::deposer, proprietes.intervalle());
    }

    @Bean
    public DepotsPlanifiesAdaptateur depotsPlanifies() {
        return depots;
    }
}
