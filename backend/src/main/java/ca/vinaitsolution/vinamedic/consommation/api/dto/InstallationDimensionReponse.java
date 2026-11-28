package ca.vinaitsolution.vinamedic.consommation.api.dto;

import java.util.List;
import java.util.UUID;

/** Installation proposée au filtre et ses unités. */
public record InstallationDimensionReponse(UUID id, String code, String nom, List<LieuConsommationReponse> unites) {
}
