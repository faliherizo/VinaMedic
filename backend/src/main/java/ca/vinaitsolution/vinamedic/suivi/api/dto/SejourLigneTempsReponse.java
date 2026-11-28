package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** Séjour chevauchant la fenêtre : admission, sortie effective (null si en cours) et leur jour. */
public record SejourLigneTempsReponse(UUID id, LocalDateTime admisLe, LocalDate jourAdmission, LocalDateTime sortiLe, LocalDate jourSortie) {
}
