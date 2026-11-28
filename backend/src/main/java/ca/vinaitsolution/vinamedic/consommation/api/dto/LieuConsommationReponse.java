package ca.vinaitsolution.vinamedic.consommation.api.dto;

import java.util.UUID;

/** Installation ou unité ; code et nom null si le lieu a été retiré de la structure. */
public record LieuConsommationReponse(UUID id, String code, String nom) {
}
