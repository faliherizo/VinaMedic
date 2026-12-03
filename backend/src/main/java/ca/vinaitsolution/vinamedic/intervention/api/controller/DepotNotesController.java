package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.intervention.api.dto.DepotNotesDemande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DefinirDepotNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DefinirDepotNotesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Stratégie de dépôt des notes au dossier de l'usager (VM-13c, ADR 0060), administrée avec les interfaces de l'établissement. */
@RestController
public class DepotNotesController {

    static final String CHEMIN = ParametresNotesController.CHEMIN + "/depot";

    private final ContexteLocataire contexte;
    private final DefinirDepotNotesGestionnaire definition;

    public DepotNotesController(ContexteLocataire contexte, DefinirDepotNotesGestionnaire definition) {
        this.contexte = contexte;
        this.definition = definition;
    }

    @PutMapping(CHEMIN)
    @Operation(operationId = "definirDepotNotes", summary = "Choisir la stratégie de dépôt des notes signées au dossier de l'usager")
    public ResponseEntity<Void> definir(@RequestBody DepotNotesDemande demande) {
        definition.traiter(new DefinirDepotNotesCommande(contexte.locataireId(), demande.strategie(), new DefinirDepotNotesCommande.Destination(
                Optional.ofNullable(demande.hote()).filter(hote -> !hote.isBlank()), Optional.ofNullable(demande.port()),
                Boolean.TRUE.equals(demande.estTls()))));
        return ResponseEntity.noContent().build();
    }
}
