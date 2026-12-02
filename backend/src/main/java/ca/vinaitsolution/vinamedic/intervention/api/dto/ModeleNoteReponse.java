package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.util.Map;
import java.util.UUID;

/** Modèle de note. */
public record ModeleNoteReponse(UUID id, String code, Map<String, String> libelles, String typeDocument, String corps, boolean estActif,
                                long version) {
}
