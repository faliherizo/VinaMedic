package ca.vinaitsolution.vinamedic.pharmacie.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.DateEffetDemande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.PlacerSousSurveillanceCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.RetirerDeLaSurveillanceCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.PlacerSousSurveillanceGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.RetirerDeLaSurveillanceGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Sélection datée des antibiotiques sous surveillance (VM-01, EF-24) : entrée et sortie de surveillance. */
@RestController
@RequestMapping("/api/v1/pharmacie/antimicrobiens/{id}/surveillance")
public class SurveillanceAntimicrobienController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final PlacerSousSurveillanceGestionnaire placement;
    private final RetirerDeLaSurveillanceGestionnaire retrait;

    public SurveillanceAntimicrobienController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                               PlacerSousSurveillanceGestionnaire placement,
                                               RetirerDeLaSurveillanceGestionnaire retrait) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.placement = placement;
        this.retrait = retrait;
    }

    @PostMapping
    @Operation(operationId = "placerAntimicrobienSousSurveillance")
    public ResponseEntity<Void> placer(@PathVariable UUID id, @RequestBody DateEffetDemande demande) {
        placement.traiter(new PlacerSousSurveillanceCommande(contexte.locataireId(), new AntimicrobienId(id), demande.effetDu(),
                utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/retrait")
    @Operation(operationId = "retirerAntimicrobienDeLaSurveillance")
    public ResponseEntity<Void> retirer(@PathVariable UUID id, @RequestBody DateEffetDemande demande) {
        retrait.traiter(new RetirerDeLaSurveillanceCommande(contexte.locataireId(), new AntimicrobienId(id), demande.effetDu(),
                utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
