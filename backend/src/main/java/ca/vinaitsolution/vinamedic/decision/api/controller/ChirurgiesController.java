package ca.vinaitsolution.vinamedic.decision.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.api.dto.ChirurgieReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.ChirurgiesDemande;
import ca.vinaitsolution.vinamedic.decision.api.mappeur.ProphylaxieMappeur;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireChirurgieRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerChirurgiesRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireChirurgieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerChirurgiesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.ChirurgieIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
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
import java.util.UUID;

/**
 * Cas chirurgicaux dont l'antibioprophylaxie est jugée (EF-28, ADR 0051) : liste paginée (usager ou période d'incision), lecture
 * avec son {@code ETag}.
 */
@RestController
@RequestMapping(ChirurgiesController.CHEMIN)
public class ChirurgiesController {

    static final String CHEMIN = "/api/v1/decision/chirurgies";

    private final ContexteLocataire contexte;
    private final ListerChirurgiesGestionnaire liste;
    private final LireChirurgieGestionnaire lecture;

    public ChirurgiesController(ContexteLocataire contexte, ListerChirurgiesGestionnaire liste, LireChirurgieGestionnaire lecture) {
        this.contexte = contexte;
        this.liste = liste;
        this.lecture = lecture;
    }

    @GetMapping
    @Operation(operationId = "listerChirurgies", summary = "Cas chirurgicaux, incision la plus récente d'abord")
    public PageReponse<ChirurgieReponse> lister(@ParameterObject @ModelAttribute ChirurgiesDemande demande) {
        Pagination pagination = new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT));
        return ProphylaxieMappeur.chirurgies(liste.traiter(new ListerChirurgiesRequete(contexte.locataireId(),
                Optional.ofNullable(demande.patientId()).map(PatientRef::new), Optional.ofNullable(demande.du()),
                Optional.ofNullable(demande.au()), pagination)));
    }

    @GetMapping("/{id}")
    @Operation(operationId = "lireChirurgie", summary = "Un cas chirurgical et sa version courante (ETag)")
    public ResponseEntity<ChirurgieReponse> lire(@PathVariable UUID id) {
        ChirurgieReponse chirurgie = lecture.traiter(new LireChirurgieRequete(contexte.locataireId(), new ChirurgieId(id)))
                .map(ProphylaxieMappeur::chirurgie).orElseThrow(ChirurgieIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(chirurgie.version()))).body(chirurgie);
    }
}
