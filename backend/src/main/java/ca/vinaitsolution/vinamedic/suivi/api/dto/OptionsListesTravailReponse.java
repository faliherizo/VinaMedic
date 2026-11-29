package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Choix de la création d'une liste : unités de la portée de l'utilisateur, spécialités des séjours en cours. */
public record OptionsListesTravailReponse(List<UniteListeTravailReponse> unites, List<CodeListeTravailReponse> specialites) {

    public OptionsListesTravailReponse {
        unites = List.copyOf(unites);
        specialites = List.copyOf(specialites);
    }

    /** Unité et son installation. */
    public record UniteListeTravailReponse(UUID id, String nom, UUID installationId, String installationNom) {
    }

    /** Code reçu de l'ADT et libellés du catalogue désigné (vides : non traduit). */
    public record CodeListeTravailReponse(String code, Map<String, String> libelles) {
    }
}
