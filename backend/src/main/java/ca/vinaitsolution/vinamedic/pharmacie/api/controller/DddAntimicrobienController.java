package ca.vinaitsolution.vinamedic.pharmacie.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.NouvelleDddDemande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.DefinirDddCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.DefinirDddGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** DDD de référence datée par voie (VM-01, EF-19) : une nouvelle DDD s'ajoute à l'historique, jamais ne le réécrit. */
@RestController
public class DddAntimicrobienController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final DefinirDddGestionnaire definition;

    public DddAntimicrobienController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, DefinirDddGestionnaire definition) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.definition = definition;
    }

    @PostMapping("/api/v1/pharmacie/antimicrobiens/{id}/ddd")
    @Operation(operationId = "definirDddAntimicrobien")
    public ResponseEntity<Void> definir(@PathVariable UUID id, @RequestBody NouvelleDddDemande demande) {
        definition.traiter(new DefinirDddCommande(contexte.locataireId(), new AntimicrobienId(id), demande.voie(),
                demande.quantite(), demande.unite(), demande.effetDu(), utilisateur.acteur()));
        return ResponseEntity.noContent().build();
    }
}
