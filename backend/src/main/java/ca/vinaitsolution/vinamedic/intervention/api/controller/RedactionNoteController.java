package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import ca.vinaitsolution.vinamedic.intervention.api.dto.GenerationNoteDemande;
import ca.vinaitsolution.vinamedic.intervention.api.dto.ModificationNoteDemande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.GenererNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ModifierNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.GenererNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.ModifierNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;

/** Rédaction des notes (VM-13, EF-14) : générer d'un modèle (libellés dans la langue de la personne), modifier (If-Match). */
@RestController
public class RedactionNoteController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final GenererNoteGestionnaire generation;
    private final ModifierNoteGestionnaire modification;

    public RedactionNoteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, GenererNoteGestionnaire generation,
                                   ModifierNoteGestionnaire modification) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.generation = generation;
        this.modification = modification;
    }

    @PostMapping("/api/v1/intervention/interventions/{id}/notes")
    @Operation(operationId = "genererNote", summary = "Générer une note d'un modèle pour l'intervention")
    public ResponseEntity<Void> generer(@PathVariable UUID id, @RequestBody GenerationNoteDemande demande) {
        GenererNoteGestionnaire.Generee generee = generation.traiter(new GenererNoteCommande(contexte.locataireId(), new InterventionId(id),
                demande.modeleId(), LocaleContextHolder.getLocale().toLanguageTag(), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(NotesController.NOTES + "/" + generee.id().valeur()))
                .eTag(VersionTraducteur.etiquette(new VersionAgregat(generee.version()))).build();
    }

    @PutMapping(NotesController.NOTES + "/{id}")
    @Operation(operationId = "modifierNote", summary = "Ajouter une version au texte de la note (If-Match)")
    public ResponseEntity<Void> modifier(@PathVariable UUID id,
                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                 description = SuiviInterventionController.DESCRIPTION)
                                         // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody ModificationNoteDemande demande) {
        VersionAgregat nouvelle = modification.traiter(new ModifierNoteCommande(contexte.locataireId(), new NoteId(id), demande.contenu(),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
