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
import ca.vinaitsolution.vinamedic.intervention.api.dto.ModeleNoteDemande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ModifierModeleNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.ModifierModeleNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;
import org.springframework.web.bind.annotation.PutMapping;

import java.util.Optional;
import java.util.UUID;

/** Modification d'un modèle de note sur la version lue (VM-13, ADR 0040). */
@RestController
public class ModificationModeleNoteController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ModifierModeleNoteGestionnaire modification;

    public ModificationModeleNoteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                            ModifierModeleNoteGestionnaire modification) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.modification = modification;
    }

    @PutMapping(ModelesNotesController.CHEMIN + "/{id}")
    @Operation(operationId = "modifierModeleNote", summary = "Modifier un modèle de note (If-Match)")
    public ResponseEntity<Void> modifier(@PathVariable UUID id,
                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                 description = SuiviInterventionController.DESCRIPTION)
                                         // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody ModeleNoteDemande demande) {
        VersionAgregat nouvelle = modification.traiter(new ModifierModeleNoteCommande(contexte.locataireId(), new ModeleNoteId(id),
                ModelesNotesController.saisie(demande), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)),
                utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
