package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.util.List;

/** Administrations d'un motif (DDD_ABSENTE, UNITE_NON_CONVERTIBLE, SEJOUR_INCONNU) et codes des molécules en cause. */
public record NonCalculableVue(String motif, long administrations, List<String> molecules) {

    public NonCalculableVue {
        molecules = List.copyOf(molecules);
    }
}
