package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.util.UUID;

/** Corps de {@code PUT /api/v1/pharmacie/parametres} (avec {@code If-Match}) ; un catalogue absent (null) retire sa désignation. */
public record DesignationPharmacieDemande(UUID catalogueVoiesId, UUID catalogueUnitesId) {
}
