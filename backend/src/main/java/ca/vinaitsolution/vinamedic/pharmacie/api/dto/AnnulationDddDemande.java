package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.time.LocalDate;

/** Annulation d'une DDD qui n'a pas encore pris effet : sa voie, sa date d'effet et le motif (VM-01-R). */
public record AnnulationDddDemande(String voie, LocalDate effetDu, String motif) {
}
