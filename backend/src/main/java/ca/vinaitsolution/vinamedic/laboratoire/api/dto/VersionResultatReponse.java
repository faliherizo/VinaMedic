package ca.vinaitsolution.vinamedic.laboratoire.api.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** {@code sejourId} est absent (null) pour un prélèvement hors séjour. */
public record VersionResultatReponse(int numero, String statut, UUID sejourId, UUID typeSpecimenId, List<UUID> organismeIds,
                                     LocalDateTime preleveLe, Instant recuLe) {
}
