package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Mesure suivie de l'usager connue du dépistage (VM-17) : code de l'analyse dans le catalogue que le tenant a désigné pour les
 * analyses suivies (jamais un code de laboratoire écrit dans le logiciel), valeur numérique et unité reçues, prélèvement.
 */
public record MesureSuivie(String analyse, BigDecimal valeur, String unite, LocalDateTime preleveLe) {

    public MesureSuivie {
        Objects.requireNonNull(analyse, "analyse");
        Objects.requireNonNull(valeur, "valeur");
        Objects.requireNonNull(unite, "unite");
        Objects.requireNonNull(preleveLe, "preleveLe");
    }
}
