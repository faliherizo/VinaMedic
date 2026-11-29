package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.util.List;

/** Types et résultats d'intervention du tenant, par ordre. */
public record CataloguesInterventionReponse(List<ValeurInterventionReponse> types, List<ValeurInterventionReponse> resultats) {
}
