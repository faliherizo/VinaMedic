package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.api.dto.NoteReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.NoteResumeReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.VerificationNoteReponse;
import ca.vinaitsolution.vinamedic.intervention.api.mappeur.NotesMappeur;
import ca.vinaitsolution.vinamedic.intervention.application.requete.LireNoteRequete;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerNotesRequete;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.LireNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.VerifierNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Lectures des notes évolutives (VM-13) : notes d'une intervention, une note avec son ETag, vérification de sa signature. */
@RestController
public class NotesController {

    static final String NOTES = "/api/v1/intervention/notes";

    private final ContexteLocataire contexte;
    private final ListerNotesGestionnaire liste;
    private final LireNoteGestionnaire lecture;
    private final VerifierNoteGestionnaire verification;

    public NotesController(ContexteLocataire contexte, ListerNotesGestionnaire liste, LireNoteGestionnaire lecture,
                           VerifierNoteGestionnaire verification) {
        this.contexte = contexte;
        this.liste = liste;
        this.lecture = lecture;
        this.verification = verification;
    }

    @GetMapping("/api/v1/intervention/interventions/{id}/notes")
    @Operation(operationId = "listerNotesIntervention", summary = "Notes d'une intervention (au plus 20, la plus récente d'abord)")
    public List<NoteResumeReponse> lister(@PathVariable UUID id) {
        return liste.traiter(new ListerNotesRequete(contexte.locataireId(), new InterventionId(id))).stream().map(NotesMappeur::resume)
                .toList();
    }

    @GetMapping(NOTES + "/{id}")
    @Operation(operationId = "lireNote", summary = "Une note, ses versions et signatures, et sa version courante (ETag)")
    public ResponseEntity<NoteReponse> lire(@PathVariable UUID id) {
        NoteReponse note = lecture.traiter(new LireNoteRequete(contexte.locataireId(), new NoteId(id))).map(NotesMappeur::note)
                .orElseThrow(NoteIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(note.version()))).body(note);
    }

    @GetMapping(NOTES + "/{id}/verification")
    @Operation(operationId = "verifierNote", summary = "Vérifier la dernière signature (empreinte recalculée, sceau)")
    public VerificationNoteReponse verifier(@PathVariable UUID id) {
        return verification.traiter(new LireNoteRequete(contexte.locataireId(), new NoteId(id))).map(NotesMappeur::verification)
                .orElseThrow(NoteIntrouvable::new);
    }
}
