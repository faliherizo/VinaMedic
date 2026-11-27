package ca.vinaitsolution.vinamedic.integration.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Rapport de réconciliation d'un lot de migration (ST-10). */
public record LotMigrationReponse(UUID id, String connecteur, Instant chargeLe, int lus, int traites, int sansEffet, int doublons,
                                  int rejetes, BigDecimal tauxRejet, List<Cause> causes) {

    /** Rejets d'une cause : code stable, nombre, identifiants de contrôle (MSH-10) en échantillon. */
    public record Cause(String code, int nombre, List<String> echantillons) {
    }
}
