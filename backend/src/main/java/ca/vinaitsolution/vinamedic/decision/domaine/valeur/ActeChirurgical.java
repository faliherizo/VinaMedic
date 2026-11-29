package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Chirurgie d'un usager vue du dépistage (VM-11) : type (code du catalogue du tenant), heures d'incision et de fin à l'heure locale
 * de l'établissement, comme les administrations (VM-04). Aucune autre donnée (ni chirurgien, ni salle).
 */
public record ActeChirurgical(ChirurgieId id, String typeChirurgie, LocalDateTime incisionLe, LocalDateTime finLe) {

    public ActeChirurgical {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(typeChirurgie, "typeChirurgie");
        Objects.requireNonNull(incisionLe, "incisionLe");
        Objects.requireNonNull(finLe, "finLe");
        if (!finLe.isAfter(incisionLe)) {
            throw new IllegalArgumentException("La fin d'une chirurgie suit son incision");
        }
    }
}
