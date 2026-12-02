package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ImprimerNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.ImprimerNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** PDF/A d'une note (VM-13, EF-16) : divulgation consignée avant le rendu, jamais mise en cache, servie en pièce jointe. */
@RestController
public class ImpressionNoteController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ImprimerNoteGestionnaire impression;

    public ImpressionNoteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ImprimerNoteGestionnaire impression) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.impression = impression;
    }

    @GetMapping(value = NotesController.NOTES + "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(operationId = "telechargerNotePdf", summary = "PDF/A de la note (divulgation consignée)")
    public ResponseEntity<byte[]> pdf(@PathVariable UUID id) {
        byte[] pdf = impression.traiter(new ImprimerNoteCommande(contexte.locataireId(), new NoteId(id), utilisateur.acteur(),
                LocaleContextHolder.getLocale().toLanguageTag()));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("note-" + id + ".pdf").build().toString())
                .body(pdf);
    }
}
