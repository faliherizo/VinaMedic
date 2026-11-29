package ca.vinaitsolution.vinamedic.decision.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.decision.api.dto.ConformiteProphylaxieDemande;
import ca.vinaitsolution.vinamedic.decision.api.dto.ConformiteProphylaxieReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.TypeChirurgieReponse;
import ca.vinaitsolution.vinamedic.decision.api.mappeur.ProphylaxieMappeur;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireConformiteProphylaxieRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerTypesChirurgieRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireConformiteProphylaxieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerTypesChirurgieGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Antibioprophylaxie chirurgicale (EF-28, DV-2.27) : types de chirurgie du tenant (liste bornée) et surveillance qualitative d'une
 * période (conformité par règle, calculée à la lecture, ADR 0051).
 */
@RestController
@RequestMapping("/api/v1/decision")
public class ProphylaxieController {

    private final ContexteLocataire contexte;
    private final ListerTypesChirurgieGestionnaire types;
    private final LireConformiteProphylaxieGestionnaire conformite;

    public ProphylaxieController(ContexteLocataire contexte, ListerTypesChirurgieGestionnaire types,
                                 LireConformiteProphylaxieGestionnaire conformite) {
        this.contexte = contexte;
        this.types = types;
        this.conformite = conformite;
    }

    @GetMapping("/types-chirurgie")
    @Operation(operationId = "listerTypesChirurgie", summary = "Types de chirurgie en vigueur du tenant")
    public List<TypeChirurgieReponse> types() {
        return types.traiter(new ListerTypesChirurgieRequete(contexte.locataireId())).stream().map(ProphylaxieMappeur::type).toList();
    }

    @GetMapping("/antibioprophylaxie/conformite")
    @Operation(operationId = "lireConformiteProphylaxie",
            summary = "Conformité de l'antibioprophylaxie des chirurgies d'une période, par règle (≤ 92 jours, ≤ 500 chirurgies)")
    public ConformiteProphylaxieReponse conformite(@ParameterObject @ModelAttribute ConformiteProphylaxieDemande demande) {
        return ProphylaxieMappeur.conformite(conformite.traiter(new LireConformiteProphylaxieRequete(contexte.locataireId(),
                demande.du(), demande.au())));
    }
}
