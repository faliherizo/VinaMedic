package ca.vinaitsolution.vinamedic.commun.infrastructure.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.util.Arrays;
import java.util.Set;

/**
 * Garde-fou de démarrage (VM-02b, ADR 0044), évalué à la création d'un post-traiteur d'usine, donc avant tout bean ordinaire et avant
 * toute migration Liquibase. Hors des profils {@code local} et {@code perf}, seuls les contextes de la liste blanche sont admis : le
 * contexte {@code demo} charge des comptes et un mot de passe de démonstration publics, un contexte vide vaut « tous » pour Liquibase,
 * et une expression ({@code !}, {@code or}, {@code and}, parenthèses) pourrait les sélectionner sans les nommer.
 */
@Configuration
public class ConfigurationGardeDemarrage {

    static final String CONTEXTES = "spring.liquibase.contexts";
    private static final Set<String> CONTEXTES_ADMIS = Set.of("production", "test");

    @Bean
    static BeanFactoryPostProcessor gardeDonneesDemonstration(Environment environnement) {
        verifier(environnement);
        return usine -> { };
    }

    static void verifier(Environment environnement) {
        if (environnement.matchesProfiles("local", "perf")) {
            return;
        }
        String contextes = environnement.getProperty(CONTEXTES, "");
        boolean estAdmis = !contextes.isBlank() && Arrays.stream(contextes.split(",", -1)).map(String::strip)
                .allMatch(CONTEXTES_ADMIS::contains);
        if (!estAdmis) {
            throw new IllegalStateException("Contexte Liquibase « " + contextes + " » refusé hors des profils local et perf : seuls "
                    + String.join(", ", CONTEXTES_ADMIS.stream().sorted().toList()) + " sont admis");
        }
    }
}
