package ca.vinaitsolution.vinamedic.identite.api.dto;

/** Intégrité du journal des accès (EF-34, VM-21) : maillons vérifiés, premier rang altéré (nul si la chaîne est intègre). */
public record VerificationJournalAccesReponse(boolean estIntegre, long maillons, Long premierRangAltere) {
}
