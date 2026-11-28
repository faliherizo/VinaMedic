package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Alerte publiée par le port {@code AlertesUsagers} (VM-09, VM-12), en types neutres : usager, règle, stratégie, nature,
 * priorité, état, motif, instants.
 */
public record AlertePublieeVue(UUID id, UUID patient, UUID regle, String regleCode, String strategie, String nature,
                               String prioriteCode, int prioriteRang, String etat, String motifCode,
                               Map<String, String> motifArguments, Instant emiseLe, Instant constateLe) {

    public AlertePublieeVue {
        motifArguments = Map.copyOf(motifArguments);
    }
}
