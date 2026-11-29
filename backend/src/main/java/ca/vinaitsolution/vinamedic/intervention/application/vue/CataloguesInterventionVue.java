package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.util.List;

/** Types et résultats d'intervention du tenant (catalogues désignés), pour les listes de choix et les filtres. */
public record CataloguesInterventionVue(List<ValeurInterventionVue> types, List<ValeurInterventionVue> resultats) {

    public CataloguesInterventionVue {
        types = List.copyOf(types);
        resultats = List.copyOf(resultats);
    }
}
