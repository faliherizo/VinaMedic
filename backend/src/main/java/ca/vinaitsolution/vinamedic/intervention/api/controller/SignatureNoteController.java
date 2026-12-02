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
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteSession;
import ca.vinaitsolution.vinamedic.intervention.api.dto.SignatureNoteDemande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.SignerNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.SignerNoteGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Optional;
import java.util.UUID;

/** Signature d'une note (VM-13, EF-15) : mot de passe ressaisi, méthode de la session et adresse source, version lue. */
@RestController
public class SignatureNoteController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ContexteSession session;
    private final SignerNoteGestionnaire signature;

    public SignatureNoteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ContexteSession session,
                                   SignerNoteGestionnaire signature) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.session = session;
        this.signature = signature;
    }

    @PostMapping(NotesController.NOTES + "/{id}/signature")
    @Operation(operationId = "signerNote", summary = "Signer la version courante après ressaisie du mot de passe (If-Match)")
    public ResponseEntity<Void> signer(@PathVariable UUID id,
                                       @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                               description = SuiviInterventionController.DESCRIPTION)
                                       // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                       @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                       @RequestBody SignatureNoteDemande demande, HttpServletRequest requete) {
        SignerNoteCommande.Preuve preuve = new SignerNoteCommande.Preuve(session.methode(), demande.motDePasse(),
                Optional.ofNullable(requete.getRemoteAddr()));
        VersionAgregat nouvelle = signature.traiter(new SignerNoteCommande(contexte.locataireId(), new NoteId(id), preuve,
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
