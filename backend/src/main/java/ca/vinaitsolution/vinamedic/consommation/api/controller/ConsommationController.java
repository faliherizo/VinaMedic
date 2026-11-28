package ca.vinaitsolution.vinamedic.consommation.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.consommation.api.dto.ConsommationReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.DimensionsConsommationReponse;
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
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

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

    /** Filtres répétables et page, liés aux paramètres de même nom. */
    public record FiltresIndicateurs(List<String> installation, List<String> unite, List<String> molecule, List<String> classeAtc,
                                     List<String> voie, List<String> regrouperPar, Integer page, Integer taille) {
    }

    @GetMapping("/api/v1/consommation/indicateurs")
    @Operation(operationId = "calculerConsommation")
    public ConsommationReponse calculer(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
                                        @ParameterObject FiltresIndicateurs filtres) {
        ErreursValidation erreurs = new ErreursValidation();
        Set<UUID> installations = ConsommationMappeur.identifiants(erreurs, "installation", filtres.installation());
        Set<UUID> unites = ConsommationMappeur.identifiants(erreurs, "unite", filtres.unite());
        Optional<Pagination> pagination = erreurs.champ(() -> new Pagination(Optional.ofNullable(filtres.page()).orElse(1),
                Optional.ofNullable(filtres.taille()).orElse(Pagination.TAILLE_PAR_DEFAUT)));
        erreurs.verifier();
        ConsommationVue vue = calcul.traiter(new CalculerConsommationRequete(contexte.locataireId(),
                new CriteresConsommationVue(du, au, installations, unites, valeurs(filtres.molecule()),
                        valeurs(filtres.classeAtc()), valeurs(filtres.voie()), List.copyOf(valeurs(filtres.regrouperPar())))));
        return ConsommationMappeur.consommation(vue, pagination.orElseThrow());
    }

    @GetMapping("/api/v1/consommation/dimensions")
    @Operation(operationId = "lireDimensionsConsommation")
    public DimensionsConsommationReponse dimensions() {
        return ConsommationMappeur.dimensions(dimensions.traiter(new LireDimensionsConsommationRequete(contexte.locataireId())));
    }

    private static Set<String> valeurs(List<String> valeurs) {
        return Set.copyOf(Optional.ofNullable(valeurs).orElse(List.of()));
    }
}
