package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.util.Map;
import java.util.UUID;

/** Règle qui a émis une alerte : identifiant, code et libellés. */
public record RegleAlerteReponse(UUID id, String code, Map<String, String> libelles) {
}
