package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Surveillance qualitative de l'antibioprophylaxie d'une période (EF-28) : nombre de chirurgies non annulées et, par règle
 * d'antibioprophylaxie jugeant au moins une d'entre elles, comptes et taux de conformité (conformes ÷ jugées, au dixième).
 */
public record ConformiteProphylaxieVue(LocalDate du, LocalDate au, int chirurgies, List<Regle> regles) {

    /** Comptes d'une règle ; {@code strategie} : celle de la version la plus récente qui a jugé. */
    public record Regle(UUID regleId, String code, Map<String, String> libelles, String strategie, int conformes,
                        int nonConformes, int sansObjet, Optional<BigDecimal> tauxConformite) {

        public Regle {
            libelles = Map.copyOf(libelles);
        }

        public int jugees() {
            return conformes + nonConformes;
        }
    }

    public ConformiteProphylaxieVue {
        regles = List.copyOf(regles);
    }
}
