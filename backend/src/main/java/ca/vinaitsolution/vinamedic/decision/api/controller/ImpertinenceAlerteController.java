package ca.vinaitsolution.vinamedic.decision.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.api.dto.ImpertinenceAlerteDemande;
import ca.vinaitsolution.vinamedic.decision.application.commande.DeclarerAlerteImpertinenteCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.DeclarerAlerteImpertinenteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/** Alerte déclarée impertinente, avec son motif (EF-11 : alertes impertinentes limitées), sur la version lue (ADR 0040). */
@RestController
public class ImpertinenceAlerteController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final DeclarerAlerteImpertinenteGestionnaire impertinence;

    public ImpertinenceAlerteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                        DeclarerAlerteImpertinenteGestionnaire impertinence) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.impertinence = impertinence;
    }

    @PostMapping(AlertesController.CHEMIN + "/{id}/impertinence")
    @Operation(operationId = "declarerAlerteImpertinente", summary = "L'alerte est impertinente, avec son motif (If-Match)")
    public ResponseEntity<Void> declarer(@PathVariable UUID id,
                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                 description = TraitementAlerteController.DESCRIPTION)
                                         // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody ImpertinenceAlerteDemande demande) {
        VersionAgregat nouvelle = impertinence.traiter(new DeclarerAlerteImpertinenteCommande(contexte.locataireId(),
                new AlerteId(id), demande.motif(), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)),
                utilisateur.acteur()));
        return TraitementAlerteController.etiquette(nouvelle);
    }
}
