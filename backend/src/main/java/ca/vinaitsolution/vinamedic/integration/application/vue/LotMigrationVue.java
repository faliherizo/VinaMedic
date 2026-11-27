package ca.vinaitsolution.vinamedic.integration.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Rapport de réconciliation d'un lot de migration (ST-10, règle 3). */
public record LotMigrationVue(UUID id, String connecteur, Instant chargeLe, Volumes volumes, BigDecimal tauxRejet, List<CauseVue> causes) {

    public LotMigrationVue {
        causes = List.copyOf(causes);
    }

    /** Messages lus, traités, sans effet, doublons et rejetés. */
    public record Volumes(int lus, int traites, int sansEffet, int doublons, int rejetes) {
    }

    /** Rejets d'une cause : code stable, nombre, identifiants de contrôle en échantillon. */
    public record CauseVue(String code, int nombre, List<String> echantillons) {

        public CauseVue {
            echantillons = List.copyOf(echantillons);
        }
    }
}
