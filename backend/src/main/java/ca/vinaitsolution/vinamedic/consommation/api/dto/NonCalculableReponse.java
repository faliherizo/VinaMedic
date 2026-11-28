package ca.vinaitsolution.vinamedic.consommation.api.dto;

import java.util.List;

/** Administrations d'un motif (DDD_ABSENTE, UNITE_NON_CONVERTIBLE, SEJOUR_INCONNU), comptées à part, et molécules en cause. */
public record NonCalculableReponse(String motif, long administrations, List<String> molecules) {
}
