package ca.vinaitsolution.vinamedic.integration.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Message en exception : identifiant de contrôle, événement et motif (code traduit par le client), jamais le contenu ;
 * {@code estRejouable} : contenu conservé en quarantaine, rejouable depuis l'écran (VM-04). */
public record MessageReponse(UUID id, UUID connecteurId, String controle, String evenement, String statut, String motif,
                             Instant recuLe, boolean estRejouable) {
}
