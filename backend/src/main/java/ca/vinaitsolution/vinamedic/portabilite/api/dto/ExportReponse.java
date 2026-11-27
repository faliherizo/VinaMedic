package ca.vinaitsolution.vinamedic.portabilite.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Export consigné : acteur, motif, moment de la demande. */
public record ExportReponse(UUID id, String acteur, String motif, Instant demandeeLe) {
}
