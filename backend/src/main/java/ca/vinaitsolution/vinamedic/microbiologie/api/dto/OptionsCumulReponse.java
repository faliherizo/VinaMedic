package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

import java.util.List;
import java.util.UUID;

/** Valeurs proposées aux filtres de l'antibiogramme cumulé (VM-14). */
public record OptionsCumulReponse(List<InstallationOptionCumulReponse> installations, List<UniteOptionCumulReponse> unites,
                                  List<ValeurOptionCumulReponse> typesSpecimen, List<ValeurOptionCumulReponse> organismes,
                                  List<AntimicrobienCumuleReponse> antimicrobiens, List<String> classesAtc) {

    /** Installation du tenant. */
    public record InstallationOptionCumulReponse(UUID id, String nom) {
    }

    /** Unité d'une installation. */
    public record UniteOptionCumulReponse(UUID id, UUID installationId, String nom) {
    }
}
