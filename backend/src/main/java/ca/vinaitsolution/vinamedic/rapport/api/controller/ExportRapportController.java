package ca.vinaitsolution.vinamedic.rapport.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.rapport.api.dto.ExecutionRapportDemande;
import ca.vinaitsolution.vinamedic.rapport.api.mappeur.RapportMappeur;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExecuterRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExporterRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ExporterRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.vue.FichierRapportVue;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Export d'un rapport (VM-15, EF-06) : CSV, XLSX ou PDF/A, en pièce jointe, jamais mis en cache. */
@RestController
public class ExportRapportController {

    private final ContexteLocataire contexte;
    private final ExporterRapportGestionnaire exportation;

    public ExportRapportController(ContexteLocataire contexte, ExporterRapportGestionnaire exportation) {
        this.contexte = contexte;
        this.exportation = exportation;
    }

    @PostMapping("/api/v1/rapport/exports")
    @Operation(operationId = "exporterRapport", summary = "Exporter un rapport ad hoc : format csv, xlsx ou pdf")
    public ResponseEntity<byte[]> exporter(@RequestParam String format, @RequestBody ExecutionRapportDemande demande) {
        FichierRapportVue fichier = exportation.traiter(new ExporterRapportRequete(new ExecuterRapportRequete(contexte.locataireId(),
                RapportMappeur.saisie(demande), LocaleContextHolder.getLocale().toLanguageTag()), format));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(fichier.typeMedia())).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fichier.nom()).build().toString())
                .body(fichier.contenu());
    }
}
