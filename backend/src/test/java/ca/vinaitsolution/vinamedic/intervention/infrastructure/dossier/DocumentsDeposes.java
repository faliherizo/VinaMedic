package ca.vinaitsolution.vinamedic.intervention.infrastructure.dossier;

import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentDeposeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentNoteVue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Documents déposés d'essai (VM-13c) : identités fictives, PDF réduit à son en-tête. */
final class DocumentsDeposes {

    static final UUID DEPOT = UUID.fromString("0a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d");
    static final UUID NOTE = UUID.fromString("5e130000-0000-4000-8000-0000000000aa");
    static final Instant SIGNEE = Instant.parse("2026-12-02T15:04:05Z");

    private DocumentsDeposes() {
    }

    static DocumentDeposeVue original() {
        return depose(Optional.empty(), "Tremblay|Côté", Optional.of(new DocumentNoteVue.Signature("Léa Roy", SIGNEE, 1, "ab".repeat(32))));
    }

    static DocumentDeposeVue remplacement() {
        return depose(Optional.of(1), "Tremblay", Optional.of(new DocumentNoteVue.Signature("Léa Roy", SIGNEE, 2, "cd".repeat(32))));
    }

    static DocumentDeposeVue sansSignatureNiDossier() {
        DocumentNoteVue document = new DocumentNoteVue(new DocumentNoteVue.Usager(Optional.empty(), Optional.empty(), Optional.empty(),
                "Roy", "Gisèle", LocalDate.parse("1948-03-02"), Optional.empty()), new DocumentNoteVue.TypeDocument("NOTE-ATB", "Note"),
                "Texte", Optional.empty(), new DocumentNoteVue.Edition("fr-CA", SIGNEE, 1));
        return new DocumentDeposeVue(DEPOT, NOTE, new DocumentDeposeVue.Versions(1, Optional.empty()), document, new byte[] {'%', 'P'});
    }

    private static DocumentDeposeVue depose(Optional<Integer> remplacee, String nom, Optional<DocumentNoteVue.Signature> signature) {
        DocumentNoteVue document = new DocumentNoteVue(new DocumentNoteVue.Usager(Optional.of("D-0042"), Optional.of("V-123"),
                Optional.of("TREG48530215"), nom, "Gisèle^Anne", LocalDate.parse("1948-03-02"), Optional.of("Féminin")),
                new DocumentNoteVue.TypeDocument("NOTE-ATB", "Note d'antibiogouvernance"), "Texte", signature,
                new DocumentNoteVue.Edition("fr-CA", SIGNEE, remplacee.map(version -> version + 1).orElse(1)));
        return new DocumentDeposeVue(DEPOT, NOTE, new DocumentDeposeVue.Versions(remplacee.map(version -> version + 1).orElse(1), remplacee),
                document, new byte[] {'%', 'P', 'D', 'F'});
    }
}
