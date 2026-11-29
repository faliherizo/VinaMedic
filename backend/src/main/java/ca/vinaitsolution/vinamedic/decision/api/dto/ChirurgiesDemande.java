package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Filtres de la liste des cas chirurgicaux : usager, jours d'incision du … au … inclus ; page et taille. Tous facultatifs. */
public record ChirurgiesDemande(Integer page, Integer taille, UUID patientId, LocalDate du, LocalDate au) {
}
