package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;

/** DDD de référence d'une voie, en vigueur à partir de {@code effetDu} (publiée aux modules consommateurs). */
public record DddVue(String voie, BigDecimal quantite, String unite, LocalDate effetDu) {
}
