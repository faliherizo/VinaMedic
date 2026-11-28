package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.util.List;
import java.util.UUID;

/** Installation proposée au filtre et ses unités (triées par code). */
public record InstallationDimensionVue(UUID id, String code, String nom, List<LieuConsommationVue> unites) {

    public InstallationDimensionVue {
        unites = List.copyOf(unites);
    }
}
