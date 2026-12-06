package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Choix des filtres de la liste des alertes (VM-26) : unités du tenant et leur installation, règles par code. */
public record OptionsFiltresAlertesReponse(List<UniteFiltreAlertesReponse> unites, List<RegleFiltreAlertesReponse> regles) {

    public OptionsFiltresAlertesReponse {
        unites = List.copyOf(unites);
        regles = List.copyOf(regles);
    }

    /** Unité et son installation. */
    public record UniteFiltreAlertesReponse(UUID id, String nom, UUID installationId, String installationNom) {
    }

    /** Code d'une règle et son nom par langue. */
    public record RegleFiltreAlertesReponse(String code, Map<String, String> libelles) {
    }
}
