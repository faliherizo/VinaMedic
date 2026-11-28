package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Administration d'un usager (VM-04) : molécule du référentiel, quantité et unité, voie, instant administré (heure locale de
 * l'établissement) et jour, contexte de prescription s'il a été transmis, état ({@code EN_VIGUEUR}, {@code REMPLACEE},
 * {@code ANNULEE}). Jamais le contenu du message source.
 */
public record AdministrationPatientReponse(UUID id, UUID antimicrobienId, String antimicrobienCode, String abreviation,
                                           Map<String, String> libelles, BigDecimal quantite, String unite, String voie,
                                           LocalDateTime administreeLe, LocalDate jour, String frequence,
                                           String ordonnanceSource, String identifiantSource, UUID sejourId, String etat,
                                           Instant recueLe) {
}
