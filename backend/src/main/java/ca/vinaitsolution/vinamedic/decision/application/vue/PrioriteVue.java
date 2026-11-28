package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.util.Map;

/** Échelon de l'échelle de priorité du tenant : code, rang (1 = la plus urgente) et libellés. */
public record PrioriteVue(String code, int rang, Map<String, String> libelles) {

    public PrioriteVue {
        libelles = Map.copyOf(libelles);
    }
}
