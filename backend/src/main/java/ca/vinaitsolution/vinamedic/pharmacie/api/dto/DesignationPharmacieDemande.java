package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.util.UUID;

/** Corps de {@code POST /api/v1/pharmacie/parametres} ; un catalogue absent (null) retire sa désignation. */
public record DesignationPharmacieDemande(UUID catalogueVoiesId, UUID catalogueUnitesId) {
}
