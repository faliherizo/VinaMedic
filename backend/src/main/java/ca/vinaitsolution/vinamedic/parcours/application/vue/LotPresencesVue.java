package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.util.List;

/** Présences lues, au plus la limite demandée ; {@code depasse} : il en existait davantage (le lot est alors incomplet). */
public record LotPresencesVue(List<PresenceUniteVue> elements, boolean depasse) {

    public LotPresencesVue {
        elements = List.copyOf(elements);
    }
}
