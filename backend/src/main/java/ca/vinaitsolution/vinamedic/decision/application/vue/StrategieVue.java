package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Stratégie livrée et les paramètres qu'elle déclare : l'écran en construit le formulaire de rédaction. */
public record StrategieVue(String code, String nature, List<ParametreVue> parametres) {

    public StrategieVue {
        parametres = List.copyOf(parametres);
    }

    /** Paramètre déclaré : nom, forme, obligatoire, bornes incluses. */
    public record ParametreVue(String nom, String type, boolean estObligatoire, Optional<BigDecimal> minimum,
                               Optional<BigDecimal> maximum) {
    }
}
