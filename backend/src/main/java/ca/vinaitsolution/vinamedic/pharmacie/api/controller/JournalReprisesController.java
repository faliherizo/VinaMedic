package ca.vinaitsolution.vinamedic.pharmacie.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.RepriseReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.mappeur.RepriseMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.ListerReprisesRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.ListerReprisesGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Journal des reprises d'un antimicrobien, paginé, les plus récentes d'abord (VM-01-R, CA-4). */
@RestController
public class JournalReprisesController {

    private final ContexteLocataire contexte;
    private final ListerReprisesGestionnaire journal;

    public JournalReprisesController(ContexteLocataire contexte, ListerReprisesGestionnaire journal) {
        this.contexte = contexte;
        this.journal = journal;
    }

    @GetMapping(AntimicrobienController.CHEMIN + "/{id}/reprises")
    @Operation(operationId = "listerReprisesAntimicrobien", summary = "Journal des reprises, les plus récentes d'abord")
    public PageReponse<RepriseReponse> lister(@PathVariable UUID id, @RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return RepriseMappeur.reprises(journal.traiter(new ListerReprisesRequete(contexte.locataireId(), new AntimicrobienId(id),
                new Pagination(page, taille))));
    }
}
