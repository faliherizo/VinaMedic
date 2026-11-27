package ca.vinaitsolution.vinamedic.integration.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.integration.api.dto.MessageReponse;
import ca.vinaitsolution.vinamedic.integration.api.mappeur.IntegrationMappeur;
import ca.vinaitsolution.vinamedic.integration.application.requete.ListerExceptionsRequete;
import ca.vinaitsolution.vinamedic.integration.application.requete.gestionnaire.ListerExceptionsGestionnaire;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** File des messages en exception (UI-23). */
@RestController
public class ExceptionIntegrationController {

    private final ContexteLocataire contexte;
    private final ListerExceptionsGestionnaire liste;

    public ExceptionIntegrationController(ContexteLocataire contexte, ListerExceptionsGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping("/api/v1/integration/exceptions")
    public PageReponse<MessageReponse> lister(@RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return IntegrationMappeur.exceptions(liste.traiter(new ListerExceptionsRequete(contexte.locataireId(),
                new Pagination(page, taille))));
    }
}
