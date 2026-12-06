package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.util.List;
import java.util.UUID;

/** Choix proposés aux filtres des interventions (VM-26) : unités du tenant avec leur installation. */
public record OptionsFiltresInterventionsVue(List<UniteVue> unites) {

    public OptionsFiltresInterventionsVue {
        unites = List.copyOf(unites);
    }

    /** Unité et nom de son installation. */
    public record UniteVue(UUID id, String nom, UUID installationId, String installationNom) {
    }
}
