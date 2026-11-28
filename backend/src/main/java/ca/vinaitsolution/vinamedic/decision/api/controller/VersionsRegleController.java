package ca.vinaitsolution.vinamedic.decision.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.api.dto.RefusVersionDemande;
import ca.vinaitsolution.vinamedic.decision.application.commande.ApprouverVersionCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.RefuserVersionCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.ApprouverVersionGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.RefuserVersionGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Décision sur un brouillon (P6) sous le verrou optimiste commun (ADR 0040) : approbation par une autre personne que son auteur,
 * refus motivé ; {@code If-Match} exigé, nouvelle {@code ETag} rendue.
 */
@RestController
@RequestMapping(ReglesDepistageController.CHEMIN + "/{id}/versions/{numero}")
public class VersionsRegleController {

    static final String DESCRIPTION = "Version lue de la règle (ETag), étiquette forte : \"3\"";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ApprouverVersionGestionnaire approbation;
    private final RefuserVersionGestionnaire refus;

    public VersionsRegleController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                   ApprouverVersionGestionnaire approbation, RefuserVersionGestionnaire refus) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.approbation = approbation;
        this.refus = refus;
    }

    @PostMapping("/approbation")
    @Operation(operationId = "approuverVersionRegle", summary = "Approbation d'un brouillon par une autre personne (If-Match)")
    public ResponseEntity<Void> approuver(@PathVariable UUID id, @PathVariable int numero,
                                          @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                  description = DESCRIPTION)
                                          // Exigé par le contrat ; facultatif pour Spring : son absence est un 428 métier.
                                          @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond) {
        VersionAgregat nouvelle = approbation.traiter(new ApprouverVersionCommande(contexte.locataireId(), new RegleId(id), numero,
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }

    @PostMapping("/refus")
    @Operation(operationId = "refuserVersionRegle", summary = "Refus motivé d'un brouillon (If-Match)")
    public ResponseEntity<Void> refuser(@PathVariable UUID id, @PathVariable int numero,
                                        @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                description = DESCRIPTION)
                                        @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                        @RequestBody RefusVersionDemande demande) {
        VersionAgregat nouvelle = refus.traiter(new RefuserVersionCommande(contexte.locataireId(), new RegleId(id), numero,
                demande.motif(), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
