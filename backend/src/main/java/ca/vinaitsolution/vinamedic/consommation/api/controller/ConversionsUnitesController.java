package ca.vinaitsolution.vinamedic.consommation.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.consommation.api.dto.ConversionUniteCreeeReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.ConversionUniteDemande;
import ca.vinaitsolution.vinamedic.consommation.api.dto.ConversionUniteReponse;
import ca.vinaitsolution.vinamedic.consommation.api.mappeur.ConsommationMappeur;
import ca.vinaitsolution.vinamedic.consommation.application.commande.DefinirConversionUniteCommande;
import ca.vinaitsolution.vinamedic.consommation.application.commande.gestionnaire.DefinirConversionUniteGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.requete.ListerConversionsUnitesRequete;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.ListerConversionsUnitesGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.ConversionUniteId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/** Conversions d'unités du tenant (ADR 0047) : liste paginée et définition en ajout seul. */
@RestController
@RequestMapping(ConversionsUnitesController.CHEMIN)
public class ConversionsUnitesController {

    static final String CHEMIN = "/api/v1/consommation/conversions";

    private final ContexteLocataire contexte;
    private final ListerConversionsUnitesGestionnaire liste;
    private final DefinirConversionUniteGestionnaire definition;

    public ConversionsUnitesController(ContexteLocataire contexte, ListerConversionsUnitesGestionnaire liste,
                                       DefinirConversionUniteGestionnaire definition) {
        this.contexte = contexte;
        this.liste = liste;
        this.definition = definition;
    }

    @GetMapping
    @Operation(operationId = "listerConversionsUnites")
    public PageReponse<ConversionUniteReponse> lister(@RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return ConsommationMappeur.conversions(liste.traiter(new ListerConversionsUnitesRequete(contexte.locataireId(),
                new Pagination(page, taille))));
    }

    @PostMapping
    @Operation(operationId = "definirConversionUnite")
    public ResponseEntity<ConversionUniteCreeeReponse> definir(@RequestBody ConversionUniteDemande demande) {
        ConversionUniteId id = definition.traiter(new DefinirConversionUniteCommande(contexte.locataireId(), demande.uniteSource(),
                demande.uniteCible(), demande.facteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new ConversionUniteCreeeReponse(id.valeur()));
    }
}
