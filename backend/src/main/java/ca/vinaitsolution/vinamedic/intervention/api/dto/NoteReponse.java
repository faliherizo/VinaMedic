package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Note détaillée : versions et signatures, auteurs nommés. */
public record NoteReponse(UUID id, UUID interventionId, UUID patientId, UUID modeleId, String typeDocument, String etat,
                          List<VersionNoteReponse> versions, List<SignatureNoteReponse> signatures, long version) {

    /** Une version de la note. */
    public record VersionNoteReponse(int no, String contenu, String par, String parNom, Instant le) {
    }

    /** Une signature de la note. */
    public record SignatureNoteReponse(int version, String signataire, String signataireNom, Instant le, String empreinte,
                                       String algorithme, String cle) {
    }
}
