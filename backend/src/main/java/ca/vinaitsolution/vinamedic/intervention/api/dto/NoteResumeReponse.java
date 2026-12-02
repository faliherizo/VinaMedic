package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Note d'une intervention, en résumé. */
public record NoteResumeReponse(UUID id, UUID modeleId, String typeDocument, String etat, int versionCourante, Instant modifieeLe,
                                long version) {
}
