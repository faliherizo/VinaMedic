package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.util.Map;

/** Code d'une règle et son nom par langue (fr-CA, en-CA) : choix du filtre par règle des alertes (VM-26). */
public record CodeRegleVue(String code, Map<String, String> libelles) {

    public CodeRegleVue {
        libelles = Map.copyOf(libelles);
    }
}
