package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.util.UUID;

/** Identifiant de la règle créée (son emplacement est dans {@code Location}, sa version dans {@code ETag}). */
public record RegleCreeeReponse(UUID id) {
}
