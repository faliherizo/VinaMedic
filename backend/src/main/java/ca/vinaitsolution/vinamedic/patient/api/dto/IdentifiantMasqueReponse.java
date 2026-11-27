package ca.vinaitsolution.vinamedic.patient.api.dto;

import java.util.UUID;

/** Identifiant affiché masqué ; le libellé du type vient du référentiel côté client. */
public record IdentifiantMasqueReponse(UUID id, UUID typeIdentifiantId, UUID installationId, String valeurMasquee) {
}
