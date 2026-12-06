package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.util.List;
import java.util.UUID;

/** Choix des filtres de la liste des interventions (VM-26) : unités du tenant et leur installation. */
public record OptionsFiltresInterventionsReponse(List<UniteFiltreInterventionsReponse> unites) {

    public OptionsFiltresInterventionsReponse {
        unites = List.copyOf(unites);
    }

    /** Unité et son installation. */
    public record UniteFiltreInterventionsReponse(UUID id, String nom, UUID installationId, String installationNom) {
    }
}
