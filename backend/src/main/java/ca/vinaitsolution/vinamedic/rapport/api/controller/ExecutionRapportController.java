package ca.vinaitsolution.vinamedic.rapport.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.rapport.api.dto.ExecutionRapportDemande;
import ca.vinaitsolution.vinamedic.rapport.api.dto.TableauRapportReponse;
import ca.vinaitsolution.vinamedic.rapport.api.mappeur.RapportMappeur;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExecuterModeleRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExecuterRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ExecuterModeleRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ExecuterRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModeleRapportIntrouvable;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Exécution d'un rapport ad hoc ou préconfiguré, en temps réel (VM-15, EF-05). */
@RestController
public class ExecutionRapportController {

    private final ContexteLocataire contexte;
    private final ExecuterRapportGestionnaire adHoc;
    private final ExecuterModeleRapportGestionnaire preconfigure;

    public ExecutionRapportController(ContexteLocataire contexte, ExecuterRapportGestionnaire adHoc,
                                      ExecuterModeleRapportGestionnaire preconfigure) {
        this.contexte = contexte;
        this.adHoc = adHoc;
        this.preconfigure = preconfigure;
    }

    @PostMapping("/api/v1/rapport/executions")
    @Operation(operationId = "executerRapport", summary = "Rapport ad hoc : type, période, filtres combinés, regroupement")
    public TableauRapportReponse executer(@RequestBody ExecutionRapportDemande demande) {
        return RapportMappeur.tableau(adHoc.traiter(new ExecuterRapportRequete(contexte.locataireId(), RapportMappeur.saisie(demande),
                LocaleContextHolder.getLocale().toLanguageTag())));
    }

    @GetMapping(ModelesRapportController.CHEMIN + "/{id}/execution")
    @Operation(operationId = "executerModeleRapport", summary = "Exécuter un rapport préconfiguré (période résolue au jour)")
    public TableauRapportReponse executerModele(@PathVariable UUID id) {
        return preconfigure.traiter(new ExecuterModeleRapportRequete(contexte.locataireId(), new ModeleRapportId(id),
                LocaleContextHolder.getLocale().toLanguageTag())).map(RapportMappeur::tableau).orElseThrow(ModeleRapportIntrouvable::new);
    }
}
