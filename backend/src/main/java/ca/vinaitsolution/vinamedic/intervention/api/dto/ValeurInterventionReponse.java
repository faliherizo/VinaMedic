package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.util.Map;

/** Type ou résultat d'intervention : code, libellés courants du catalogue (vides si le code n'y figure plus), en vigueur ce jour. */
public record ValeurInterventionReponse(String code, Map<String, String> libelles, boolean estEnVigueur) {
}
