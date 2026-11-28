package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

import java.util.Map;
import java.util.UUID;

/** Valeur de catalogue proposée (type de spécimen, organisme). */
public record ValeurOptionCumulReponse(UUID id, String code, Map<String, String> libelles) {
}
