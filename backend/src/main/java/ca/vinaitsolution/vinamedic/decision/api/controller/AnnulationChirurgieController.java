package ca.vinaitsolution.vinamedic.decision.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.api.dto.AnnulationChirurgieDemande;
import ca.vinaitsolution.vinamedic.decision.application.commande.AnnulerChirurgieCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.AnnulerChirurgieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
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

/** Annulation motivée d'un cas chirurgical saisi par erreur (EF-28), sur la version lue (ADR 0040) : 204 et nouvelle ETag. */
@RestController
public class AnnulationChirurgieController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final AnnulerChirurgieGestionnaire annulation;

    public AnnulationChirurgieController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                         AnnulerChirurgieGestionnaire annulation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.annulation = annulation;
    }

    @PostMapping(ChirurgiesController.CHEMIN + "/{id}/annulation")
    @Operation(operationId = "annulerChirurgie", summary = "Le cas chirurgical saisi par erreur est annulé, avec son motif (If-Match)")
    public ResponseEntity<Void> annuler(@PathVariable UUID id,
                                        @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                description = TraitementAlerteController.DESCRIPTION)
                                        // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                        @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                        @RequestBody AnnulationChirurgieDemande demande) {
        VersionAgregat nouvelle = annulation.traiter(new AnnulerChirurgieCommande(contexte.locataireId(), new ChirurgieId(id),
                demande.motif(), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return TraitementAlerteController.etiquette(nouvelle);
    }
}
