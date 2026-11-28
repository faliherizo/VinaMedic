package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** DDD de référence d'une voie, en vigueur de {@code effetDu} jusqu'à la suivante de la même voie (VM-01, ADR 0041). */
public record DddDatee(String voie, BigDecimal quantite, String unite, LocalDate effetDu) {

    public DddDatee {
        Objects.requireNonNull(voie, "voie");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(unite, "unite");
        Objects.requireNonNull(effetDu, "effetDu");
        if (quantite.signum() <= 0) {
            throw new IllegalArgumentException("quantite");
        }
    }
}
