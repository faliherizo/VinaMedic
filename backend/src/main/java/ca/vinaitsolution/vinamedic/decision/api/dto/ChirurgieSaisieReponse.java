package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.util.UUID;

/** Identifiant du cas saisi (son emplacement est dans {@code Location}, sa version dans {@code ETag}). */
public record ChirurgieSaisieReponse(UUID id) {
}
