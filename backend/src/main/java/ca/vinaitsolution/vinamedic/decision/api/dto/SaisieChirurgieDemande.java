package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.time.LocalDateTime;
import java.util.UUID;

/** Cas chirurgical saisi (EF-28) : usager (identifiant interne), type du catalogue du tenant, heures locales d'incision et de fin. */
public record SaisieChirurgieDemande(UUID patientId, String typeChirurgie, LocalDateTime incisionLe, LocalDateTime finLe) {
}
