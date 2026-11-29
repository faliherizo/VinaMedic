package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.time.LocalDate;

/** Période d'incision jugée, du … au … inclus (92 jours au plus). */
public record ConformiteProphylaxieDemande(LocalDate du, LocalDate au) {
}
