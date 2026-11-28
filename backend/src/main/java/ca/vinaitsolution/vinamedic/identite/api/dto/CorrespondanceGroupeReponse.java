package ca.vinaitsolution.vinamedic.identite.api.dto;

import java.util.UUID;

/** Correspondance groupe d'annuaire → rôle du tenant. */
public record CorrespondanceGroupeReponse(UUID id, String groupe, UUID roleId) {
}
