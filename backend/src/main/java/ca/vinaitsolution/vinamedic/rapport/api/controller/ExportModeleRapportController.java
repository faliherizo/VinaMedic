package ca.vinaitsolution.vinamedic.rapport.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExporterModeleRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ExporterModeleRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.vue.FichierRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModeleRapportIntrouvable;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Export d'un rapport préconfiguré (EF-05, EF-06 ; VM-15b) : le poste ne donne que le modèle et le format ; critères et période
 * — fixe ou glissante — sont ceux du modèle, résolus par le serveur au jour de l'export.
 */
@RestController
public class ExportModeleRapportController {

    private final ContexteLocataire contexte;
    private final ExporterModeleRapportGestionnaire exportation;

    public ExportModeleRapportController(ContexteLocataire contexte, ExporterModeleRapportGestionnaire exportation) {
        this.contexte = contexte;
        this.exportation = exportation;
    }

    @GetMapping(ModelesRapportController.CHEMIN + "/{id}/export")
    @Operation(operationId = "exporterModeleRapport", summary = "Exporter un rapport préconfiguré : format csv, xlsx ou pdf, période "
            + "résolue par le serveur")
    public ResponseEntity<byte[]> exporter(@PathVariable UUID id, @RequestParam String format) {
        FichierRapportVue fichier = exportation.traiter(new ExporterModeleRapportRequete(contexte.locataireId(), new ModeleRapportId(id),
                format, LocaleContextHolder.getLocale().toLanguageTag())).orElseThrow(ModeleRapportIntrouvable::new);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(fichier.typeMedia())).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fichier.nom()).build().toString())
                .body(fichier.contenu());
    }
}
