package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.util.Objects;
import java.util.Optional;

/** Vérification d'une note (EF-15) : statut et, si elle a été signée, la dernière signature (signataire nommé, instant). */
public record VerificationNoteVue(String statut, Optional<NoteVue.SignatureVue> signature) {

    public VerificationNoteVue {
        Objects.requireNonNull(statut, "statut");
        Objects.requireNonNull(signature, "signature");
    }
}
