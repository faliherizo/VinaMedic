package ca.vinaitsolution.vinamedic.microbiologie.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.AntibiogrammeCumuleReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.FiltresCumulDemande;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.OptionsCumulReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.mappeur.CumulMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.api.traducteur.FiltresCumulTraducteur;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.CalculerAntibiogrammeCumuleRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.ExporterAntibiogrammeCumuleRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.LireOptionsCumulRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.CalculerAntibiogrammeCumuleGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.ExporterAntibiogrammeCumuleGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.LireOptionsCumulGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Antibiogrammes cumulés (EF-18, VM-14) : calcul à la lecture, export CSV / XLSX, valeurs proposées aux filtres. */
@RestController
@RequestMapping("/api/v1/microbiologie/antibiogrammes-cumules")
public class AntibiogrammeCumuleController {

    private static final String PROBLEME = "application/problem+json";
    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ContexteLocataire contexte;
    private final CalculerAntibiogrammeCumuleGestionnaire calcul;
    private final ExporterAntibiogrammeCumuleGestionnaire export;
    private final LireOptionsCumulGestionnaire options;

    public AntibiogrammeCumuleController(ContexteLocataire contexte, CalculerAntibiogrammeCumuleGestionnaire calcul,
                                         ExporterAntibiogrammeCumuleGestionnaire export, LireOptionsCumulGestionnaire options) {
        this.contexte = contexte;
        this.calcul = calcul;
        this.export = export;
        this.options = options;
    }

    @GetMapping
    @Operation(operationId = "calculerAntibiogrammeCumule", summary = "Premier isolat par usager et période (CLSI M39), seuil du tenant")
    @ApiResponse(responseCode = "200", description = "Antibiogramme cumulé de la période et du périmètre")
    @ApiResponse(responseCode = "400", description = "Filtre invalide, nommé dans erreurs[].champ (RFC 9457)",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Permission microbiologie.cumul.lire requise")
    public AntibiogrammeCumuleReponse calculer(@ParameterObject @ModelAttribute FiltresCumulDemande demande) {
        return CumulMappeur.antibiogramme(calcul.traiter(new CalculerAntibiogrammeCumuleRequete(contexte.locataireId(),
                FiltresCumulTraducteur.filtres(demande))));
    }

    @GetMapping("/export")
    @Operation(operationId = "exporterAntibiogrammeCumule", summary = "Même calcul, en fichier CSV ou XLSX (format=csv|xlsx)")
    @ApiResponse(responseCode = "200", description = "Fichier joint (Content-Disposition) : période, périmètre, seuil et version des "
            + "paramètres, puis le tableau (VM-14b)", content = {
                @Content(mediaType = "text/csv", schema = @Schema(type = "string", format = "binary")),
                @Content(mediaType = XLSX, schema = @Schema(type = "string", format = "binary"))})
    @ApiResponse(responseCode = "400", description = "Filtre ou format invalide, nommé dans erreurs[].champ (RFC 9457)",
            content = @Content(mediaType = PROBLEME, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Permission microbiologie.cumul.exporter requise")
    public ResponseEntity<byte[]> exporter(@ParameterObject @ModelAttribute FiltresCumulDemande demande,
                                           @RequestParam(required = false) String format) {
        return CumulMappeur.fichier(export.traiter(new ExporterAntibiogrammeCumuleRequete(contexte.locataireId(),
                FiltresCumulTraducteur.filtres(demande), Optional.ofNullable(format))));
    }

    @GetMapping("/options")
    @Operation(operationId = "lireOptionsAntibiogrammeCumule")
    @ApiResponse(responseCode = "200", description = "Valeurs proposées aux filtres")
    @ApiResponse(responseCode = "403", description = "Permission microbiologie.lire requise")
    public OptionsCumulReponse options() {
        return CumulMappeur.options(options.traiter(new LireOptionsCumulRequete(contexte.locataireId())));
    }
}
