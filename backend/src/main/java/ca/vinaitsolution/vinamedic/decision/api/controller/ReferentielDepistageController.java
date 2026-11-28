package ca.vinaitsolution.vinamedic.decision.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.decision.api.dto.PrioriteAlerteReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.StrategieDepistageReponse;
import ca.vinaitsolution.vinamedic.decision.api.mappeur.DecisionMappeur;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerPrioritesRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerPrioritesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerStrategiesGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Ce qui sert à lire et rédiger les règles : échelle de priorité du tenant (EF-11) et stratégies livrées (EF-23). Listes bornées. */
@RestController
@RequestMapping("/api/v1/decision")
public class ReferentielDepistageController {

    private final ContexteLocataire contexte;
    private final ListerPrioritesGestionnaire priorites;
    private final ListerStrategiesGestionnaire strategies;

    public ReferentielDepistageController(ContexteLocataire contexte, ListerPrioritesGestionnaire priorites,
                                          ListerStrategiesGestionnaire strategies) {
        this.contexte = contexte;
        this.priorites = priorites;
        this.strategies = strategies;
    }

    @GetMapping("/priorites")
    @Operation(operationId = "listerPrioritesAlerte", summary = "Échelle de priorité des alertes du tenant")
    public List<PrioriteAlerteReponse> priorites() {
        return priorites.traiter(new ListerPrioritesRequete(contexte.locataireId())).stream().map(DecisionMappeur::priorite).toList();
    }

    @GetMapping("/strategies")
    @Operation(operationId = "listerStrategiesDepistage", summary = "Stratégies de dépistage livrées et leurs paramètres")
    public List<StrategieDepistageReponse> strategies() {
        return strategies.traiter().stream().map(DecisionMappeur::strategie).toList();
    }
}
