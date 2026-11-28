package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.util.List;

/** Référentiel lu, au plus la borne du port ; {@code depasse} : le tenant en compte davantage (lecture incomplète, à refuser). */
public record CatalogueDddVue(List<AntimicrobienDddVue> elements, boolean depasse) {

    public CatalogueDddVue {
        elements = List.copyOf(elements);
    }
}
