package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.util.UUID;

/** Identifiant de l'antimicrobien créé (également dans l'en-tête {@code Location}). */
public record AntimicrobienCreeReponse(UUID id) {
}
