package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.intervention.api.dto.SignatureNotesDemande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DefinirSignatureNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DefinirSignatureNotesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Qui scelle les notes signées du tenant (VM-13d, ADR 0061) : la plateforme ou le certificat de l'établissement. */
@RestController
public class SignatureParametresController {

    static final String CHEMIN = ParametresNotesController.CHEMIN + "/signature";

    private final ContexteLocataire contexte;
    private final DefinirSignatureNotesGestionnaire definition;

    public SignatureParametresController(ContexteLocataire contexte, DefinirSignatureNotesGestionnaire definition) {
        this.contexte = contexte;
        this.definition = definition;
    }

    @PutMapping(CHEMIN)
    @Operation(operationId = "definirSignatureNotes", summary = "Choisir qui scelle les notes signées : plateforme ou établissement")
    public ResponseEntity<Void> definir(@RequestBody SignatureNotesDemande demande) {
        definition.traiter(new DefinirSignatureNotesCommande(contexte.locataireId(), demande.strategie()));
        return ResponseEntity.noContent().build();
    }
}
