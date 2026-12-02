package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.util.Map;
import java.util.Objects;

/** Nombre d'alertes d'une règle dans un état (rapport des alertes, VM-15). */
public record CompteAlertesVue(String regle, Map<String, String> libelles, String etat, long nombre) {

    public CompteAlertesVue {
        Objects.requireNonNull(regle, "regle");
        libelles = Map.copyOf(libelles);
        Objects.requireNonNull(etat, "etat");
    }
}
