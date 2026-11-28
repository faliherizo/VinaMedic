package ca.vinaitsolution.vinamedic.organisation.application.vue;

import java.util.List;
import java.util.UUID;

/** Installation et ses unités (triées par code), publiées pour nommer les lieux d'un calcul. */
public record InstallationStructureVue(UUID id, String code, String nom, List<UniteVue> unites) {

    public InstallationStructureVue {
        unites = List.copyOf(unites);
    }
}
