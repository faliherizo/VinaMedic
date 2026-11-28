package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Version d'un antibiogramme ; {@code sejourId} est absent (null) pour un prélèvement hors séjour. */
public record VersionAntibiogrammeReponse(int numero, String statut, OrganismeAntibiogrammeReponse organisme, UUID typeSpecimenId,
                                          UUID sejourId, LocalDateTime preleveLe, Instant recuLe,
                                          List<SensibiliteReponse> sensibilites) {
}
