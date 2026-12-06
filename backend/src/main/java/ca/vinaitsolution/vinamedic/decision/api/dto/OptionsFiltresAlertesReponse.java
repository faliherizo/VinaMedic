package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Choix des filtres de la liste des alertes (VM-26) : unités du tenant et leur installation, règles par code. */
public record OptionsFiltresAlertesReponse(List<UniteReponse> unites, List<RegleReponse> regles) {

    public OptionsFiltresAlertesReponse {
        unites = List.copyOf(unites);
        regles = List.copyOf(regles);
    }

    /** Unité et son installation. */
    public record UniteReponse(UUID id, String nom, UUID installationId, String installationNom) {
    }

    /** Code d'une règle et son nom par langue. */
    public record RegleReponse(String code, Map<String, String> libelles) {
    }
}
