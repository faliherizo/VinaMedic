package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.time.LocalDate;

/** Date jusqu'à laquelle l'alerte est reportée : demain au plus tôt, dans un an au plus. */
public record ReportAlerteDemande(LocalDate jusquAu) {
}
