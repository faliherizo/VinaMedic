package ca.vinaitsolution.vinamedic.consommation.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.consommation.api.dto.ConsommationReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.DimensionsConsommationReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.FiltresIndicateursDemande;
import ca.vinaitsolution.vinamedic.consommation.api.mappeur.ConsommationMappeur;
import ca.vinaitsolution.vinamedic.consommation.application.requete.CalculerConsommationRequete;
import ca.vinaitsolution.vinamedic.consommation.application.requete.LireDimensionsConsommationRequete;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.CalculerConsommationGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.LireDimensionsConsommationGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.CriteresConsommationVue;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

/**
 * Consommation des antimicrobiens (VM-07, EF-08) : DDD, DOT, LOT pour 1 000 jours-présence d'une période (jours inclus) et d'une
 * population filtrée (paramètres répétables, ET entre filtres, OU entre valeurs), ventilés selon {@code regrouperPar}.
 */
@RestController
public class ConsommationController {

    private final ContexteLocataire contexte;
    private final CalculerConsommationGestionnaire calcul;
    private final LireDimensionsConsommationGestionnaire dimensions;

    public ConsommationController(ContexteLocataire contexte, CalculerConsommationGestionnaire calcul,
                                  LireDimensionsConsommationGestionnaire dimensions) {
        this.contexte = contexte;
        this.calcul = calcul;
        this.dimensions = dimensions;
    }

    @GetMapping("/api/v1/consommation/indicateurs")
    @Operation(operationId = "calculerConsommation")
    public ConsommationReponse calculer(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
                                        @ParameterObject FiltresIndicateursDemande filtres) {
        Pagination pagination = new Pagination(Optional.ofNullable(filtres.page()).orElse(1),
                Optional.ofNullable(filtres.taille()).orElse(Pagination.TAILLE_PAR_DEFAUT));
        ConsommationVue vue = calcul.traiter(new CalculerConsommationRequete(contexte.locataireId(),
                new CriteresConsommationVue(du, au, Set.copyOf(filtres.installation()), Set.copyOf(filtres.unite()),
                        Set.copyOf(filtres.molecule()), Set.copyOf(filtres.classeAtc()), Set.copyOf(filtres.voie()),
                        filtres.regrouperPar(), Set.copyOf(filtres.medecin()))));
        return ConsommationMappeur.consommation(vue, vue.page(pagination));
    }

    @GetMapping("/api/v1/consommation/dimensions")
    @Operation(operationId = "lireDimensionsConsommation")
    public DimensionsConsommationReponse dimensions() {
        return ConsommationMappeur.dimensions(dimensions.traiter(new LireDimensionsConsommationRequete(contexte.locataireId())));
    }
}
