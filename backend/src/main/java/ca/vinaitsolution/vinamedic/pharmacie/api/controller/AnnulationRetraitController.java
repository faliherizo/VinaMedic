package ca.vinaitsolution.vinamedic.pharmacie.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.MotifRepriseDemande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.AnnulerRetraitCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.AnnulerRetraitGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Annulation motivée du retrait de surveillance programmé (VM-01-R, ADR 0057), sur la version lue : la période redevient en cours. */
@RestController
public class AnnulationRetraitController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final AnnulerRetraitGestionnaire annulation;

    public AnnulationRetraitController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                       AnnulerRetraitGestionnaire annulation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.annulation = annulation;
    }

    @PostMapping(AntimicrobienController.CHEMIN + "/{id}/surveillance/retrait/annulation")
    @Operation(operationId = "annulerRetraitSurveillance", summary = "Annule le retrait de surveillance programmé, avec un motif")
    public ResponseEntity<Void> annuler(@PathVariable UUID id,
                                        @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                description = RepriseDddController.VERSION_LUE)
                                        // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                        @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                        @RequestBody MotifRepriseDemande demande) {
        return RepriseDddController.etiquette(annulation.traiter(new AnnulerRetraitCommande(contexte.locataireId(),
                new AntimicrobienId(id), demande.motif(), RepriseDddController.lue(siCorrespond), utilisateur.acteur())));
    }
}
