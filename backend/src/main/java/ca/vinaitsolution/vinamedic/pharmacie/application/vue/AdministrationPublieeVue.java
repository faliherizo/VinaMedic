package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Administration en vigueur publiée par le port {@code AdministrationsPatient} (types neutres) : lue par {@code consommation}
 * (VM-07) et {@code suivi} (VM-08).
 */
public record AdministrationPublieeVue(UUID id, Optional<UUID> sejourId, String antimicrobienCode, BigDecimal quantite,
                                       String unite, String voie, LocalDateTime administreeLe, LocalDate jour,
                                       Optional<String> frequence) {
}
