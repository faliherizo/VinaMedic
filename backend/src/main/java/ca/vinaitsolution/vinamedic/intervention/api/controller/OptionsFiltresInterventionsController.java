package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.intervention.api.dto.OptionsFiltresInterventionsReponse.UniteFiltreInterventionsReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.OptionsFiltresInterventionsReponse;
import ca.vinaitsolution.vinamedic.intervention.application.requete.LireOptionsFiltresInterventionsRequete;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.LireOptionsFiltresInterventionsGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Choix des filtres de la liste des interventions (VM-26, EF-04) : unités de la portée de l'utilisateur ; types et résultats sont aux catalogues. */
@RestController
public class OptionsFiltresInterventionsController {

    private final ContexteLocataire contexte;
    private final LireOptionsFiltresInterventionsGestionnaire options;

    public OptionsFiltresInterventionsController(ContexteLocataire contexte, LireOptionsFiltresInterventionsGestionnaire options) {
        this.contexte = contexte;
        this.options = options;
    }

    @GetMapping(InterventionsController.CHEMIN + "/options")
    @Operation(operationId = "lireOptionsFiltresInterventions", summary = "Choix des filtres des interventions : unités de la portée de l'utilisateur")
    public OptionsFiltresInterventionsReponse options() {
        return new OptionsFiltresInterventionsReponse(options.traiter(new LireOptionsFiltresInterventionsRequete(contexte.locataireId()))
                .unites().stream().map(unite -> new UniteFiltreInterventionsReponse(unite.id(), unite.nom(), unite.installationId(),
                        unite.installationNom())).toList());
    }
}
