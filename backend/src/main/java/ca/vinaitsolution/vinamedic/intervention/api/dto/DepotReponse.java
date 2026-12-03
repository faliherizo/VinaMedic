package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Dépôt d'une note (VM-13c) : note, version déposée, version remplacée (vide : original), stratégie, statut, tentatives, dernier motif
 * d'échec (code), création, dernier traitement. Aucune donnée de l'usager.
 */
public record DepotReponse(UUID id, UUID noteId, int version, Integer versionRemplacee, String strategie, String statut, int tentatives,
                           String motif, Instant creeLe, Instant traiteLe) {
}
