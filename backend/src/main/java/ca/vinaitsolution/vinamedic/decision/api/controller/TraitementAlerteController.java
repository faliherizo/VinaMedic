package ca.vinaitsolution.vinamedic.decision.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.api.dto.ReportAlerteDemande;
import ca.vinaitsolution.vinamedic.decision.application.commande.MarquerAlerteVueCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.ReporterAlerteCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.MarquerAlerteVueGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.ReporterAlerteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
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
 * Traitement d'une alerte (EF-11) sous le verrou optimiste commun (ADR 0040) : vue, report à une date ; {@code If-Match} exigé
 * (428 sans), 409 nommant l'auteur de la version courante, nouvelle {@code ETag} rendue.
 */
@RestController
@RequestMapping(AlertesController.CHEMIN + "/{id}")
public class TraitementAlerteController {

    static final String DESCRIPTION = "Version lue (ETag), étiquette forte : \"3\"";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final MarquerAlerteVueGestionnaire vue;
    private final ReporterAlerteGestionnaire report;

    public TraitementAlerteController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, MarquerAlerteVueGestionnaire vue,
                                      ReporterAlerteGestionnaire report) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.vue = vue;
        this.report = report;
    }

    @PostMapping("/vue")
    @Operation(operationId = "marquerAlerteVue", summary = "L'alerte nouvelle a été vue (If-Match)")
    public ResponseEntity<Void> marquerVue(@PathVariable UUID id,
                                           @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                   description = DESCRIPTION)
                                           // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                           @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond) {
        VersionAgregat nouvelle = vue.traiter(new MarquerAlerteVueCommande(contexte.locataireId(), new AlerteId(id),
                VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return etiquette(nouvelle);
    }

    @PostMapping("/report")
    @Operation(operationId = "reporterAlerte", summary = "Report de l'alerte à une date choisie (If-Match)")
    public ResponseEntity<Void> reporter(@PathVariable UUID id,
                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                 description = DESCRIPTION)
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody ReportAlerteDemande demande) {
        VersionAgregat nouvelle = report.traiter(new ReporterAlerteCommande(contexte.locataireId(), new AlerteId(id),
                demande.jusquAu(), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)), utilisateur.acteur()));
        return etiquette(nouvelle);
    }

    static ResponseEntity<Void> etiquette(VersionAgregat version) {
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(version)).build();
    }
}
