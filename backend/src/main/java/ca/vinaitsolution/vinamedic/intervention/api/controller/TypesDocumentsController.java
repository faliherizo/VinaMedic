package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.intervention.api.dto.ValeurInterventionReponse;
import ca.vinaitsolution.vinamedic.intervention.api.mappeur.InterventionMappeur;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerTypesDocumentsGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Types de document du tenant (VM-13b, EF-14) : choix proposés à la saisie d'un modèle de note. */
@RestController
public class TypesDocumentsController {

    static final String CHEMIN = "/api/v1/intervention/types-documents";

    private final ContexteLocataire contexte;
    private final ListerTypesDocumentsGestionnaire liste;

    public TypesDocumentsController(ContexteLocataire contexte, ListerTypesDocumentsGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping(CHEMIN)
    @Operation(operationId = "listerTypesDocuments", summary = "Types de document du catalogue désigné, par ordre puis code")
    public List<ValeurInterventionReponse> lister() {
        return liste.traiter(contexte.locataireId()).stream().map(InterventionMappeur::valeur).toList();
    }
}
