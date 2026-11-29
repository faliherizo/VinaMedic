package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.util.List;

/** Séjours en cours rendus par {@code SejoursEnCours} (VM-09) ; {@code depasse} : la limite demandée est dépassée, lot incomplet. */
public record LotSejoursEnCoursVue(List<SejourEnCoursVue> sejours, boolean depasse) {

    public LotSejoursEnCoursVue {
        sejours = List.copyOf(sejours);
    }
}
