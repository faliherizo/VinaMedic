package ca.vinaitsolution.vinamedic.decision.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.api.dto.AlerteReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.AlertesDemande;
import ca.vinaitsolution.vinamedic.decision.api.dto.OptionsFiltresAlertesReponse;
import ca.vinaitsolution.vinamedic.decision.api.mappeur.DecisionMappeur;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireAlerteRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireOptionsFiltresAlertesRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerAlertesRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireAlerteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireOptionsFiltresAlertesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerAlertesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.FiltresAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Alertes du tenant (EF-11, EF-04) : liste paginée côté serveur, triée par rang de priorité puis dernier constat, filtres combinés à
 * valeurs multiples (état, priorité, règle, unité), nouvelles du jour et usager ; choix des filtres ; lecture d'une alerte avec son
 * {@code ETag}.
 */
@RestController
@RequestMapping(AlertesController.CHEMIN)
public class AlertesController {

    static final String CHEMIN = "/api/v1/decision/alertes";

    private final ContexteLocataire contexte;
    private final ListerAlertesGestionnaire liste;
    private final LireAlerteGestionnaire lecture;
    private final LireOptionsFiltresAlertesGestionnaire options;

    public AlertesController(ContexteLocataire contexte, ListerAlertesGestionnaire liste, LireAlerteGestionnaire lecture,
                             LireOptionsFiltresAlertesGestionnaire options) {
        this.contexte = contexte;
        this.liste = liste;
        this.lecture = lecture;
        this.options = options;
    }

    @GetMapping
    @Operation(operationId = "listerAlertes", summary = "Alertes, par rang de priorité puis dernier constat")
    public PageReponse<AlerteReponse> lister(@ParameterObject @ModelAttribute AlertesDemande demande) {
        Pagination pagination = new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT));
        FiltresAlertes filtres = FiltresAlertes.saisis(Set.copyOf(demande.etat()), Set.copyOf(demande.priorite()),
                Set.copyOf(demande.regle()), Set.copyOf(demande.unite()));
        return DecisionMappeur.alertes(liste.traiter(new ListerAlertesRequete(contexte.locataireId(), filtres,
                Boolean.TRUE.equals(demande.nouvellesDuJour()), Optional.ofNullable(demande.patientId()).map(PatientRef::new),
                pagination)));
    }

    @GetMapping("/options")
    @Operation(operationId = "lireOptionsFiltresAlertes", summary = "Choix des filtres des alertes : unités du tenant, règles")
    public OptionsFiltresAlertesReponse options() {
        return DecisionMappeur.options(options.traiter(new LireOptionsFiltresAlertesRequete(contexte.locataireId())));
    }

    @GetMapping("/{id}")
    @Operation(operationId = "lireAlerte", summary = "Une alerte et sa version courante (ETag)")
    public ResponseEntity<AlerteReponse> lire(@PathVariable UUID id) {
        AlerteReponse alerte = lecture.traiter(new LireAlerteRequete(contexte.locataireId(), new AlerteId(id)))
                .map(DecisionMappeur::alerte).orElseThrow(AlerteIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(alerte.version()))).body(alerte);
    }
}
