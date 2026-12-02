package ca.vinaitsolution.vinamedic.pharmacie.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.AnnulationDddDemande;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.CorrectionDddDemande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.AnnulerDddCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.CorrigerDddCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.AnnulerDddGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.CorrigerDddGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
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
 * Reprise d'une DDD (VM-01-R, ADR 0057) : annulation d'une DDD qui n'a pas encore pris effet, correction d'une DDD en vigueur —
 * motivées, sur la version lue ({@code If-Match} ; 428 sans), rendant la nouvelle version ({@code ETag}).
 */
@RestController
@RequestMapping(AntimicrobienController.CHEMIN + "/{id}/ddd")
public class RepriseDddController {

    static final String VERSION_LUE = "Version lue (ETag), étiquette forte : \"3\"";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final AnnulerDddGestionnaire annulation;
    private final CorrigerDddGestionnaire correction;

    public RepriseDddController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, AnnulerDddGestionnaire annulation,
                                CorrigerDddGestionnaire correction) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.annulation = annulation;
        this.correction = correction;
    }

    @PostMapping("/annulation")
    @Operation(operationId = "annulerDddAntimicrobien", summary = "Annule une DDD qui n'a pas encore pris effet, avec un motif")
    public ResponseEntity<Void> annuler(@PathVariable UUID id,
                                        @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                description = VERSION_LUE)
                                        // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                        @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                        @RequestBody AnnulationDddDemande demande) {
        return etiquette(annulation.traiter(new AnnulerDddCommande(contexte.locataireId(), new AntimicrobienId(id), demande.voie(),
                demande.effetDu(), demande.motif(), lue(siCorrespond), utilisateur.acteur())));
    }

    @PostMapping("/correction")
    @Operation(operationId = "corrigerDddAntimicrobien", summary = "Corrige une DDD déjà en vigueur, avec un motif")
    public ResponseEntity<Void> corriger(@PathVariable UUID id,
                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                 description = VERSION_LUE)
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody CorrectionDddDemande demande) {
        return etiquette(correction.traiter(new CorrigerDddCommande(contexte.locataireId(), new AntimicrobienId(id),
                new CorrigerDddCommande.Dose(demande.voie(), demande.effetDu(), demande.quantite(), demande.unite()), demande.motif(),
                lue(siCorrespond), utilisateur.acteur())));
    }

    static VersionAgregat lue(String siCorrespond) {
        return VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
    }

    static ResponseEntity<Void> etiquette(VersionAgregat nouvelle) {
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
