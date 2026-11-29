package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.api.dto.CorrectionInterventionDemande;
import ca.vinaitsolution.vinamedic.intervention.api.dto.SuiviInterventionDemande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.CorrigerInterventionCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.SuivreInterventionCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.CorrigerInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.SuivreInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Suivi daté et correction motivée d'une intervention (EF-13, ADR 0051), sous le verrou optimiste commun (ADR 0040) :
 * {@code If-Match} exigé (428 sans), 409 nommant l'auteur de la version courante, nouvelle {@code ETag} rendue.
 */
@RestController
@RequestMapping(InterventionsController.CHEMIN + "/{id}")
public class SuiviInterventionController {

    static final String DESCRIPTION = "Version lue (ETag), étiquette forte : \"3\"";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final SuivreInterventionGestionnaire suivi;
    private final CorrigerInterventionGestionnaire correction;

    public SuiviInterventionController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, SuivreInterventionGestionnaire suivi,
                                       CorrigerInterventionGestionnaire correction) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.suivi = suivi;
        this.correction = correction;
    }

    @PostMapping("/suivis")
    @Operation(operationId = "suivreIntervention", summary = "Ajouter un suivi daté (If-Match)")
    public ResponseEntity<Void> suivre(@PathVariable UUID id,
                                       @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                               description = DESCRIPTION)
                                       // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                       @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                       @RequestBody SuiviInterventionDemande demande) {
        VersionAgregat nouvelle = suivi.traiter(new SuivreInterventionCommande(contexte.locataireId(), new InterventionId(id),
                new SuivreInterventionCommande.Demande(demande.date(), demande.commentaire(), facultatif(demande.resultat())),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return etiquette(nouvelle);
    }

    @PostMapping("/corrections")
    @Operation(operationId = "corrigerIntervention", summary = "Corriger par une entrée motivée (If-Match)")
    public ResponseEntity<Void> corriger(@PathVariable UUID id,
                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                 description = DESCRIPTION)
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody CorrectionInterventionDemande demande) {
        VersionAgregat nouvelle = correction.traiter(new CorrigerInterventionCommande(contexte.locataireId(), new InterventionId(id),
                new CorrigerInterventionCommande.Demande(demande.motif(), facultatif(demande.type()), facultatif(demande.resultat()),
                        facultatif(demande.recommandation())),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return etiquette(nouvelle);
    }

    private static Optional<String> facultatif(String valeur) {
        return Optional.ofNullable(valeur).filter(texte -> !texte.isBlank());
    }

    private static ResponseEntity<Void> etiquette(VersionAgregat version) {
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(version)).build();
    }
}
