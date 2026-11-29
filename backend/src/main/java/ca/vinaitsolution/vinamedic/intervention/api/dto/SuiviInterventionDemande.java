package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.time.LocalDate;

/** Suivi daté : jour du suivi (du jour de l'intervention à aujourd'hui), commentaire, code du résultat obtenu (facultatif). */
public record SuiviInterventionDemande(LocalDate date, String commentaire, String resultat) {
}
