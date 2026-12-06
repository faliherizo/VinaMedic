package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.util.List;
import java.util.UUID;

/** Choix proposés aux filtres des alertes (VM-26) : unités du tenant avec leur installation, règles par code. */
public record OptionsFiltresAlertesVue(List<UniteVue> unites, List<CodeRegleVue> regles) {

    public OptionsFiltresAlertesVue {
        unites = List.copyOf(unites);
        regles = List.copyOf(regles);
    }

    /** Unité et nom de son installation. */
    public record UniteVue(UUID id, String nom, UUID installationId, String installationNom) {
    }
}
