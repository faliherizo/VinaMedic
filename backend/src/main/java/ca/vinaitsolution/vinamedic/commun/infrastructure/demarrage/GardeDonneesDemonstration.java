package ca.vinaitsolution.vinamedic.commun.infrastructure.demarrage;

import org.springframework.core.env.Environment;

import java.util.Arrays;
import java.util.Locale;

/**
 * Garde-fou de démarrage (VM-02b) : hors des profils {@code local} et {@code perf}, aucun contexte Liquibase {@code demo} — il charge
 * des comptes et un mot de passe de démonstration publics — ni contexte vide, que Liquibase interprète comme « tous ». Vérifié avant
 * toute création de bean, donc avant toute migration.
 */
public final class GardeDonneesDemonstration {

    static final String CONTEXTES = "spring.liquibase.contexts";
    private static final String DEMONSTRATION = "demo";

    private GardeDonneesDemonstration() {
    }

    public static void verifier(Environment environnement) {
        if (environnement.matchesProfiles("local", "perf")) {
            return;
        }
        String contextes = environnement.getProperty(CONTEXTES, "");
        boolean chargeLaDemonstration = contextes.isBlank() || Arrays.stream(contextes.split(","))
                .map(contexte -> contexte.strip().toLowerCase(Locale.ROOT)).anyMatch(DEMONSTRATION::equals);
        if (chargeLaDemonstration) {
            throw new IllegalStateException("Contexte Liquibase « " + contextes + " » refusé hors des profils local et perf : il "
                    + "chargerait les données de démonstration");
        }
    }
}
