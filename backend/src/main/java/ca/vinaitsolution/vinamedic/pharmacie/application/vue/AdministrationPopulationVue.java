package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Administration en vigueur publiée au calcul de la consommation (types neutres) : usager, séjour transmis, produit, instant, médecin
 * prescripteur s'il est transmis (VM-18).
 */
public record AdministrationPopulationVue(UUID patientId, Optional<UUID> sejourId, String antimicrobienCode, BigDecimal quantite,
                                          String unite, String voie, LocalDateTime administreeLe, LocalDate jour,
                                          Optional<PrescripteurVue> prescripteur) {
}
