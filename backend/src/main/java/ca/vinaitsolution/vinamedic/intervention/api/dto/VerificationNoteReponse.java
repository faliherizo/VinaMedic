package ca.vinaitsolution.vinamedic.intervention.api.dto;

/** Vérification : INTACTE, ALTEREE ou NON_SIGNEE, et la dernière signature s'il y en a une. */
public record VerificationNoteReponse(String statut, NoteReponse.SignatureNoteReponse signature) {
}
