package ca.vinaitsolution.vinamedic.suivi.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.api.dto.DestinataireSuiviReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.SuiviUsagerReponse;
import ca.vinaitsolution.vinamedic.suivi.api.mappeur.ListesTravailApiMappeur;
import ca.vinaitsolution.vinamedic.suivi.api.traducteur.ListesTravailTraducteur;
import ca.vinaitsolution.vinamedic.suivi.application.requete.LireSuiviUsagerRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ListerDestinatairesRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.LireSuiviUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ListerDestinatairesGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Suivi d'un usager (EF-17) : responsable et version (ETag si suivi) ; personnes à qui le confier. */
@RestController
public class SuiviUsagerController {

    static final String CHEMIN = "/api/v1/patients/{id}/suivi";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireSuiviUsagerGestionnaire lecture;
    private final ListerDestinatairesGestionnaire destinataires;

    public SuiviUsagerController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireSuiviUsagerGestionnaire lecture,
                                 ListerDestinatairesGestionnaire destinataires) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.destinataires = destinataires;
    }

    @GetMapping(CHEMIN)
    @Operation(operationId = "lireSuiviUsager", summary = "Responsable du suivi de l'usager et sa version (ETag)")
    public ResponseEntity<SuiviUsagerReponse> lire(@PathVariable UUID id) {
        SuiviUsagerReponse reponse = lecture.traiter(new LireSuiviUsagerRequete(contexte.locataireId(), new UsagerRef(id),
                utilisateur.acteur())).map(ListesTravailApiMappeur::suivi).orElseThrow(PatientInconnu::new);
        ResponseEntity.BodyBuilder corps = ResponseEntity.ok().cacheControl(CacheControl.noStore());
        if (reponse.version() != null) {
            corps.eTag(VersionTraducteur.etiquette(new VersionAgregat(reponse.version())));
        }
        return corps.body(reponse);
    }

    @GetMapping("/api/v1/suivi/destinataires")
    @Operation(operationId = "listerDestinatairesSuivi", summary = "Personnes habilitées à qui confier le suivi d'un usager")
    public ResponseEntity<PageReponse<DestinataireSuiviReponse>> destinataires(@RequestParam(required = false) Integer page,
                                                                               @RequestParam(required = false) Integer taille) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ListesTravailApiMappeur.page(destinataires.traiter(
                new ListerDestinatairesRequete(contexte.locataireId(), ListesTravailTraducteur.pagination(page, taille))),
                ListesTravailApiMappeur::destinataire));
    }
}
