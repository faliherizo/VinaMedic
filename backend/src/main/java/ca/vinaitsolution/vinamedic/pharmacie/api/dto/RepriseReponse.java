package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Entrée du journal des reprises (VM-01-R) : nature ({@code ANNULATION_DDD}, {@code CORRECTION_DDD}, {@code ANNULATION_RETRAIT}),
 * voie et date reprises, DDD avant et après, fin programmée effacée, motif, auteur (nom affiché) et instant. Champs absents : nuls.
 */
public record RepriseReponse(String nature, String voie, LocalDate date, DddReponse avant, DddReponse apres, LocalDate finAvant,
                             String motif, String auteur, Instant le) {
}
