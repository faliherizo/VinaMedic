package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.intervention.application.commande.OperationDepotCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.RecupererDepotGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.RejouerDepotGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DepotId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Gestes sur un dépôt (VM-13c, ADR 0060) : le système de l'établissement récupère le PDF/A (divulgation consignée à son nom) puis
 * accuse la récupération ; l'administration rejoue un dépôt en échec.
 */
@RestController
public class OperationsDepotController {

    /** Le compte qui récupère, le gestionnaire de la récupération, celui du rejeu. */
    public record Gestionnaires(RecupererDepotGestionnaire recuperation, RejouerDepotGestionnaire rejeu) {
    }

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final Gestionnaires gestionnaires;

    public OperationsDepotController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, RecupererDepotGestionnaire recuperation,
                                     RejouerDepotGestionnaire rejeu) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.gestionnaires = new Gestionnaires(recuperation, rejeu);
    }

    @GetMapping(value = DepotsController.CHEMIN + "/{id}/document", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(operationId = "recupererDocumentDepot", summary = "PDF/A de la version déposée (divulgation consignée)")
    public ResponseEntity<byte[]> document(@PathVariable UUID id) {
        byte[] pdf = gestionnaires.recuperation().document(commande(id));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("depot-" + id + ".pdf").build().toString())
                .body(pdf);
    }

    @PostMapping(DepotsController.CHEMIN + "/{id}/accuse")
    @Operation(operationId = "accuserDepot", summary = "Accuser la récupération d'un dépôt")
    public ResponseEntity<Void> accuser(@PathVariable UUID id) {
        gestionnaires.recuperation().accuser(commande(id));
        return ResponseEntity.noContent().build();
    }

    @PostMapping(DepotsController.CHEMIN + "/{id}/rejeu")
    @Operation(operationId = "rejouerDepot", summary = "Rejouer un dépôt en échec")
    public ResponseEntity<Void> rejouer(@PathVariable UUID id) {
        gestionnaires.rejeu().traiter(commande(id));
        return ResponseEntity.noContent().build();
    }

    private OperationDepotCommande commande(UUID id) {
        return new OperationDepotCommande(contexte.locataireId(), new DepotId(id), utilisateur.acteur());
    }
}
