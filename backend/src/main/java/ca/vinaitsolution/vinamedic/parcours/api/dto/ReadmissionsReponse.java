package ca.vinaitsolution.vinamedic.parcours.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Taux de réadmission (ST-18) : comptes, taux en pourcentage (nul sans séjour index), délai appliqué et page du détail. */
public record ReadmissionsReponse(long sejoursIndex, long readmissions, BigDecimal taux, int delaiJours, List<Ligne> elements, int page, int taille,
                                  long total, long totalPages) {

    /** Une réadmission : séjour index, séjour de réadmission et écart en jours ; aucun renseignement nominatif. */
    @Schema(name = "LigneReadmission")
    public record Ligne(UUID sejourIndex, String visiteIndex, LocalDateTime sortiLe, UUID patientId, UUID sejourReadmission, UUID installationReadmission,
                        LocalDateTime readmisLe, long joursEcart) {
    }
}
