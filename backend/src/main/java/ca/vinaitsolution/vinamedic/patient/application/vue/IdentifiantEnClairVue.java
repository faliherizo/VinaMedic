package ca.vinaitsolution.vinamedic.patient.application.vue;

import java.time.Instant;
import java.util.Optional;

/**
 * Identifiant d'un patient avec sa valeur déchiffrée, pour l'export de portabilité (MT-09 a). La valeur n'apparaît jamais dans
 * {@link #toString()} (ADR 0006, règle 11).
 */
public record IdentifiantEnClairVue(String id, String patientId, String typeIdentifiantId, Optional<String> installationId, String valeur,
                                    Instant creeLe) {

    @Override
    public String toString() {
        return "IdentifiantEnClairVue[id=" + id + ", valeur=***]";
    }
}
