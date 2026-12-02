package ca.vinaitsolution.vinamedic.rapport.api.controller;

import ca.vinaitsolution.vinamedic.rapport.api.dto.TypeRapportReponse;
import ca.vinaitsolution.vinamedic.rapport.api.mappeur.RapportMappeur;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ListerTypesRapportGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Catalogue des types de rapport (VM-15, EF-07). */
@RestController
public class TypesRapportController {

    private final ListerTypesRapportGestionnaire types;

    public TypesRapportController(ListerTypesRapportGestionnaire types) {
        this.types = types;
    }

    @GetMapping("/api/v1/rapport/types")
    @Operation(operationId = "listerTypesRapport", summary = "Types de rapport : filtres admis et regroupements")
    public List<TypeRapportReponse> lister() {
        return types.traiter().stream().map(RapportMappeur::type).toList();
    }
}
