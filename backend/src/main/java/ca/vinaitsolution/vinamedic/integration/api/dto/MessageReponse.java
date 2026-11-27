package ca.vinaitsolution.vinamedic.integration.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Message en exception : identifiant de contrôle, événement et motif (code traduit par le client), jamais le contenu. */
public record MessageReponse(UUID id, UUID connecteurId, String controle, String evenement, String statut, String motif,
                             Instant recuLe) {
}
