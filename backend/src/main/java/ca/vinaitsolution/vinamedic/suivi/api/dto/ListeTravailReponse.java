package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.util.UUID;

/** Liste de travail : nature de la portée ({@code UNITE|SPECIALITE|PERSONNELLE}) et sa référence, version (ETag). */
public record ListeTravailReponse(UUID id, String nom, String nature, UUID uniteId, String specialiteCode, long version) {
}
