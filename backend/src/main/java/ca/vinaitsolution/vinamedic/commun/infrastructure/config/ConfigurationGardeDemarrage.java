package ca.vinaitsolution.vinamedic.commun.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.infrastructure.demarrage.GardeDonneesDemonstration;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/** Garde-fous évalués avant la création de tout bean, donc avant les migrations Liquibase (VM-02b). */
@Configuration
public class ConfigurationGardeDemarrage {

    @Bean
    static BeanFactoryPostProcessor gardeDonneesDemonstration(Environment environnement) {
        GardeDonneesDemonstration.verifier(environnement);
        return usine -> { };
    }
}
