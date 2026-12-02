package ca.vinaitsolution.vinamedic.rapport.application.vue;

import java.util.Map;
import java.util.Objects;

/** Valeur proposée à un filtre de rapport (VM-15b) : ce qui est envoyé au calcul et ses libellés par langue. */
public record ValeurFiltreVue(String valeur, Map<String, String> libelles) {

    public ValeurFiltreVue {
        Objects.requireNonNull(valeur, "valeur");
        libelles = Map.copyOf(libelles);
    }
}
