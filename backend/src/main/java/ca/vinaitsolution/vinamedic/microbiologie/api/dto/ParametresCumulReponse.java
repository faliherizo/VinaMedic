package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

import java.util.List;
import java.util.UUID;

/** Paramètres de l'antibiogramme cumulé en vigueur (version = ETag) et spécimens proposés (catalogue des spécimens). */
public record ParametresCumulReponse(int seuilMinimal, List<UUID> specimensDepistage, long version,
                                     List<ValeurOptionCumulReponse> specimens) {
}
