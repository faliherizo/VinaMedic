package ca.vinaitsolution.vinamedic.audit.api.dto;

import java.time.LocalDate;

/** Période du dossier de preuves (jours inclusifs, 366 au plus). */
public record DossierPreuvesDemande(LocalDate debut, LocalDate fin) {
}
