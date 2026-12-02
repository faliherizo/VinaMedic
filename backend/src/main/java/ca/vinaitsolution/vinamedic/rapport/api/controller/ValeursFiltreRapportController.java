package ca.vinaitsolution.vinamedic.rapport.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.rapport.api.dto.ValeurFiltreReponse;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ListerValeursFiltreRequete;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ListerValeursFiltreGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Valeurs proposées à un filtre de rapport (VM-15b) : installations, unités, molécules, classes ATC, organismes, règles, types. */
@RestController
public class ValeursFiltreRapportController {

    private final ContexteLocataire contexte;
    private final ListerValeursFiltreGestionnaire valeurs;

    public ValeursFiltreRapportController(ContexteLocataire contexte, ListerValeursFiltreGestionnaire valeurs) {
        this.contexte = contexte;
        this.valeurs = valeurs;
    }

    @GetMapping("/api/v1/rapport/filtres/{filtre}/valeurs")
    @Operation(operationId = "listerValeursFiltreRapport", summary = "Valeurs proposées à un filtre de rapport")
    public List<ValeurFiltreReponse> lister(@PathVariable String filtre) {
        return valeurs.traiter(new ListerValeursFiltreRequete(contexte.locataireId(), filtre)).stream()
                .map(valeur -> new ValeurFiltreReponse(valeur.valeur(), valeur.libelles())).toList();
    }
}
