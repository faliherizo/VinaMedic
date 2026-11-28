package ca.vinaitsolution.vinamedic.decision.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.api.dto.RegleDepistageReponse;
import ca.vinaitsolution.vinamedic.decision.api.mappeur.DecisionMappeur;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerReglesRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireRegleRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireRegleGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerReglesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Règles de dépistage du tenant (EF-10, EF-19, EF-23) : liste paginée par code et lecture avec {@code ETag}. */
@RestController
@RequestMapping(ReglesDepistageController.CHEMIN)
public class ReglesDepistageController {

    static final String CHEMIN = "/api/v1/decision/regles";

    private final ContexteLocataire contexte;
    private final ListerReglesGestionnaire liste;
    private final LireRegleGestionnaire lecture;

    public ReglesDepistageController(ContexteLocataire contexte, ListerReglesGestionnaire liste, LireRegleGestionnaire lecture) {
        this.contexte = contexte;
        this.liste = liste;
        this.lecture = lecture;
    }

    @GetMapping
    @Operation(operationId = "listerReglesDepistage", summary = "Règles de dépistage et leurs versions, par code")
    public PageReponse<RegleDepistageReponse> lister(@RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return DecisionMappeur.regles(liste.traiter(new ListerReglesRequete(contexte.locataireId(), new Pagination(page, taille))));
    }

    @GetMapping("/{id}")
    @Operation(operationId = "lireRegleDepistage", summary = "Une règle, ses versions et sa version courante (ETag)")
    public ResponseEntity<RegleDepistageReponse> lire(@PathVariable UUID id) {
        RegleDepistageReponse regle = lecture.traiter(new LireRegleRequete(contexte.locataireId(), new RegleId(id)))
                .map(DecisionMappeur::regle).orElseThrow(RegleIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(regle.version()))).body(regle);
    }
}
