package ca.vinaitsolution.vinamedic.integration.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.integration.api.dto.ReceptionReponse;
import ca.vinaitsolution.vinamedic.integration.api.mappeur.IntegrationMappeur;
import ca.vinaitsolution.vinamedic.integration.application.commande.RejouerMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RejouerMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Rejeu d'un message en quarantaine depuis l'écran des exceptions (EF-21, VM-04) : 200 avec l'issue obtenue (le message peut
 * rester en exception sous un nouveau motif) ; le contenu n'est jamais rendu.
 */
@RestController
public class RejeuMessageController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final RejouerMessageGestionnaire rejeu;

    public RejeuMessageController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, RejouerMessageGestionnaire rejeu) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.rejeu = rejeu;
    }

    @PostMapping("/api/v1/integration/exceptions/{id}/rejeu")
    @Operation(operationId = "rejouerMessageEnException")
    public ReceptionReponse rejouer(@PathVariable UUID id) {
        return IntegrationMappeur.reception(rejeu.traiter(new RejouerMessageCommande(contexte.locataireId(), new MessageId(id),
                utilisateur.acteur())));
    }
}
