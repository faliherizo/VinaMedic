package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.util.Objects;

/** Jours-présence d'une unité sur la période (recensement de fin de journée, convention de {@code parcours}). */
public record JoursPresenceLieu(Lieu lieu, long jours) {

    public JoursPresenceLieu {
        Objects.requireNonNull(lieu, "lieu");
        if (jours < 0) {
            throw new IllegalArgumentException("jours");
        }
    }
}
