package ca.vinaitsolution.vinamedic.suivi.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Objects;

/**
 * Réglage de la ligne du temps déclaré par l'exploitant (VM-08, ADR 0049) : jours sans administration qui ne rompent pas un
 * antibiotique (0 à 3, défaut 1). Une valeur hors bornes empêche le démarrage.
 */
@ConfigurationProperties("vinamedic.suivi.ligne-temps")
public record ProprietesSuivi(Integer joursSansAdministrationToleres) {

    public ProprietesSuivi {
        joursSansAdministrationToleres = Objects.requireNonNullElse(joursSansAdministrationToleres, 1);
    }
}
