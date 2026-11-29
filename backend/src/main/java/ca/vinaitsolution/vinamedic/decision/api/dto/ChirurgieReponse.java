package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Cas chirurgical (EF-28) : usager (identifiant interne), type, heures locales d'incision et de fin, source, nom de l'auteur de la
 * saisie (jamais son sujet), annulation éventuelle et son motif, version (ETag).
 */
public record ChirurgieReponse(UUID id, UUID patientId, TypeChirurgieReponse typeChirurgie, LocalDateTime incisionLe,
                               LocalDateTime finLe, String source, String saisiePar, Instant saisieLe, boolean estAnnulee,
                               Instant annuleeLe, String motifAnnulation, long version) {
}
