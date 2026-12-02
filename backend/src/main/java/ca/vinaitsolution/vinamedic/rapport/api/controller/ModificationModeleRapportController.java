package ca.vinaitsolution.vinamedic.rapport.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.rapport.api.dto.ModeleRapportDemande;
import ca.vinaitsolution.vinamedic.rapport.api.mappeur.RapportMappeur;
import ca.vinaitsolution.vinamedic.rapport.application.commande.ModifierModeleRapportCommande;
import ca.vinaitsolution.vinamedic.rapport.application.commande.gestionnaire.ModifierModeleRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Modification d'un rapport préconfiguré sur la version lue (VM-15, ADR 0040). */
@RestController
public class ModificationModeleRapportController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ModifierModeleRapportGestionnaire modification;

    public ModificationModeleRapportController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                               ModifierModeleRapportGestionnaire modification) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.modification = modification;
    }

    @PutMapping(ModelesRapportController.CHEMIN + "/{id}")
    @Operation(operationId = "modifierModeleRapport", summary = "Modifier un rapport préconfiguré (If-Match)")
    public ResponseEntity<Void> modifier(@PathVariable UUID id,
                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                 description = "Version lue (ETag), étiquette forte : \"3\"")
                                         // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody ModeleRapportDemande demande) {
        VersionAgregat nouvelle = modification.traiter(new ModifierModeleRapportCommande(contexte.locataireId(), new ModeleRapportId(id),
                demande.libelles(), RapportMappeur.saisie(demande), new ModifierModeleRapportCommande.Revue(
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur())));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
