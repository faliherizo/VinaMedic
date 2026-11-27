package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.time.LocalDate;

/** Période de surveillance : {@code fin} exclue, absente tant que la période est en cours. */
public record PeriodeSurveillanceReponse(LocalDate debut, LocalDate fin) {
}
