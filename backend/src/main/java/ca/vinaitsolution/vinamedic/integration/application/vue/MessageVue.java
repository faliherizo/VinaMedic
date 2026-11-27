package ca.vinaitsolution.vinamedic.integration.application.vue;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Trace d'un message (en-tête et issue, aucun contenu). */
public record MessageVue(UUID id, UUID connecteurId, String controle, String evenement, String statut, Optional<String> motif,
                         Instant recuLe) {
}
