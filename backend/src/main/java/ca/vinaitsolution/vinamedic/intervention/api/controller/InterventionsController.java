package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.api.dto.CataloguesInterventionReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.InterventionReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.InterventionResumeReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.InterventionsDemande;
import ca.vinaitsolution.vinamedic.intervention.api.mappeur.InterventionMappeur;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresInterventions;
import ca.vinaitsolution.vinamedic.intervention.application.requete.LireInterventionRequete;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerCataloguesInterventionRequete;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerInterventionsRequete;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.LireInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerCataloguesInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerInterventionsGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.InterventionIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Lectures des interventions (EF-13) : liste paginée côté serveur, de la plus récente à la plus ancienne, filtrable par usager, type,
 * résultat et « en attente » ; une intervention et son historique avec son {@code ETag} ; catalogues des types et résultats.
 */
@RestController
public class InterventionsController {

    static final String CHEMIN = "/api/v1/intervention/interventions";

    private final ContexteLocataire contexte;
    private final Lectures lectures;

    /** Les trois cas d'utilisation de lecture. */
    public record Lectures(ListerInterventionsGestionnaire liste, LireInterventionGestionnaire lecture,
                           ListerCataloguesInterventionGestionnaire catalogues) {
    }

    public InterventionsController(ContexteLocataire contexte, ListerInterventionsGestionnaire liste,
                                   LireInterventionGestionnaire lecture, ListerCataloguesInterventionGestionnaire catalogues) {
        this.contexte = contexte;
        this.lectures = new Lectures(liste, lecture, catalogues);
    }

    @GetMapping(CHEMIN)
    @Operation(operationId = "listerInterventions", summary = "Interventions, de la plus récente à la plus ancienne")
    public PageReponse<InterventionResumeReponse> lister(@ParameterObject @ModelAttribute InterventionsDemande demande) {
        Pagination pagination = new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT));
        CriteresInterventions criteres = new CriteresInterventions(Optional.ofNullable(demande.patientId()), code(demande.type()),
                code(demande.resultat()), Boolean.TRUE.equals(demande.enAttente()));
        return InterventionMappeur.interventions(lectures.liste().traiter(new ListerInterventionsRequete(contexte.locataireId(),
                criteres, pagination)));
    }

    @GetMapping(CHEMIN + "/{id}")
    @Operation(operationId = "lireIntervention", summary = "Une intervention, son historique et sa version courante (ETag)")
    public ResponseEntity<InterventionReponse> lire(@PathVariable UUID id) {
        InterventionReponse intervention = lectures.lecture().traiter(new LireInterventionRequete(contexte.locataireId(),
                new InterventionId(id))).map(InterventionMappeur::intervention).orElseThrow(InterventionIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(intervention.version()))).body(intervention);
    }

    @GetMapping("/api/v1/intervention/catalogues")
    @Operation(operationId = "listerCataloguesIntervention", summary = "Types et résultats d'intervention du tenant")
    public CataloguesInterventionReponse catalogues() {
        return InterventionMappeur.catalogues(lectures.catalogues().traiter(new ListerCataloguesInterventionRequete(
                contexte.locataireId())));
    }

    private static Optional<String> code(String valeur) {
        return Optional.ofNullable(valeur).filter(code -> !code.isBlank());
    }
}
