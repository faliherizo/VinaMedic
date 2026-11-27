package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Corps de {@code POST …/{id}/ddd} : DDD de la voie, en vigueur à partir de {@code effetDu} (obligatoire). */
public record NouvelleDddDemande(String voie, BigDecimal quantite, String unite, LocalDate effetDu) {
}
