package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.util.Map;
import java.util.Objects;

/** Valeur d'un catalogue désigné (type ou résultat d'intervention) : code, libellés par langue, en vigueur ou non ce jour. */
public record ValeurInterventionVue(String code, Map<String, String> libelles, boolean estEnVigueur) {

    public ValeurInterventionVue {
        Objects.requireNonNull(code, "code");
        libelles = Map.copyOf(libelles);
    }

    /** Valeur dont le catalogue ne connaît plus le code (retirée du catalogue ou catalogue redésigné) : le code seul. */
    public static ValeurInterventionVue inconnue(String code) {
        return new ValeurInterventionVue(code, Map.of(), false);
    }
}
