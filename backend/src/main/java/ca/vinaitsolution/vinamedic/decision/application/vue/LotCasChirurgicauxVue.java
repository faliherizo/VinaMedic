package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Chirurgies d'une période (au plus la limite demandée) et indication d'un dépassement : jamais un résultat tronqué en silence. */
public record LotCasChirurgicauxVue(List<CasChirurgical> elements, boolean depasse) {

    /** Chirurgie non annulée d'un usager. */
    public record CasChirurgical(UUID id, UUID patientId, String typeChirurgie, LocalDateTime incisionLe, LocalDateTime finLe) {
    }

    public LotCasChirurgicauxVue {
        elements = List.copyOf(elements);
    }
}
