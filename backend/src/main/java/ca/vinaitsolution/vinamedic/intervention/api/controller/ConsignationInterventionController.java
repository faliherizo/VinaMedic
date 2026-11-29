package ca.vinaitsolution.vinamedic.intervention.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.api.dto.InterventionConsigneeReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.NouvelleInterventionDemande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ConsignerInterventionCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.ConsignerInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;

/**
 * Consignation d'une intervention (EF-13). En réponse à une alerte, {@code If-Match} porte la version lue de l'alerte (séquence
 * S2, ADR 0040) : 428 sans, 409 nommant l'auteur si l'alerte a changé, et l'alerte passe à « traitée » avec l'intervention.
 */
@RestController
public class ConsignationInterventionController {

    static final String DESCRIPTION = "Version lue de l'alerte (ETag de GET /api/v1/decision/alertes/{id}), exigée avec alerteId : \"3\"";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ConsignerInterventionGestionnaire consignation;

    public ConsignationInterventionController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                              ConsignerInterventionGestionnaire consignation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.consignation = consignation;
    }

    @PostMapping(InterventionsController.CHEMIN)
    @Operation(operationId = "consignerIntervention", summary = "Consigner une intervention (If-Match : version de l'alerte)")
    public ResponseEntity<InterventionConsigneeReponse> consigner(
            @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, description = DESCRIPTION)
            @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
            @RequestBody NouvelleInterventionDemande demande) {
        Optional<VersionAgregat> versionAlerte = demande.alerteId() == null ? Optional.empty()
                : Optional.of(VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)));
        InterventionId id = consignation.traiter(new ConsignerInterventionCommande(contexte.locataireId(),
                new ConsignerInterventionCommande.Demande(demande.patientId(), Optional.ofNullable(demande.alerteId()), demande.type(),
                        demande.recommandation(), Optional.ofNullable(demande.resultat()).filter(code -> !code.isBlank())),
                versionAlerte, utilisateur.acteur()));
        return ResponseEntity.created(URI.create(InterventionsController.CHEMIN + "/" + id.valeur()))
                .eTag(VersionTraducteur.etiquette(VersionAgregat.INITIALE)).body(new InterventionConsigneeReponse(id.valeur()));
    }
}
