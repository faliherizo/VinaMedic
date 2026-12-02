package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Correction d'une DDD déjà en vigueur : sa voie et sa date d'effet, la quantité et l'unité corrigées, le motif (VM-01-R). */
public record CorrectionDddDemande(String voie, LocalDate effetDu, BigDecimal quantite, String unite, String motif) {
}
