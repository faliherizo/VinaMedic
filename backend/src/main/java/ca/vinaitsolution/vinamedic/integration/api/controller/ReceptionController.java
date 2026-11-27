package ca.vinaitsolution.vinamedic.integration.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.integration.api.dto.ReceptionReponse;
import ca.vinaitsolution.vinamedic.integration.api.mappeur.IntegrationMappeur;
import ca.vinaitsolution.vinamedic.integration.application.commande.RecevoirMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RecevoirMessageGestionnaire;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Réception des messages HL7 v2 (ST-01) déposés par le moteur d'interface du tenant. Toujours 200 une fois le message lisible :
 * un message en exception est accepté (la source ne doit pas le renvoyer en boucle) et visible dans UI-23.
 */
@RestController
public class ReceptionController {

    private final ContexteLocataire contexte;
    private final RecevoirMessageGestionnaire reception;

    public ReceptionController(ContexteLocataire contexte, RecevoirMessageGestionnaire reception) {
        this.contexte = contexte;
        this.reception = reception;
    }

    @PostMapping(path = "/api/v1/integration/connecteurs/{code}/messages", consumes = MediaType.TEXT_PLAIN_VALUE)
    public ReceptionReponse recevoir(@PathVariable String code, @RequestBody String contenu) {
        return IntegrationMappeur.reception(reception.traiter(new RecevoirMessageCommande(contexte.locataireId(), code,
                contenu)));
    }
}
