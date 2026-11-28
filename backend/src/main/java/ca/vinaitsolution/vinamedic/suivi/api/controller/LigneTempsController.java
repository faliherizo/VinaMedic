package ca.vinaitsolution.vinamedic.suivi.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.suivi.api.dto.LigneTempsReponse;
import ca.vinaitsolution.vinamedic.suivi.api.mappeur.LigneTempsMappeur;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ConsulterLigneTempsRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ConsulterLigneTempsGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Ligne du temps de l'usager (VM-08, EF-12, séquence S2) : antibiotiques, cultures, FSC, CRP, créatinine et dosages sur un même axe
 * de jours civils ; consultation consignée avant la divulgation (EF-34), réponse jamais mise en cache.
 */
@RestController
public class LigneTempsController {

    private final ContexteLocataire locataire;
    private final ContexteUtilisateur utilisateur;
    private final ConsulterLigneTempsGestionnaire ligneTemps;

    public LigneTempsController(ContexteLocataire locataire, ContexteUtilisateur utilisateur,
                                ConsulterLigneTempsGestionnaire ligneTemps) {
        this.locataire = locataire;
        this.utilisateur = utilisateur;
        this.ligneTemps = ligneTemps;
    }

    @GetMapping("/api/v1/patients/{id}/ligne-temps")
    @Operation(operationId = "consulterLigneTempsPatient")
    public ResponseEntity<LigneTempsReponse> consulter(@PathVariable("id") UUID patientId,
                                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                                       LocalDate du,
                                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                                       LocalDate au) {
        LigneTempsReponse reponse = LigneTempsMappeur.ligneTemps(ligneTemps.traiter(new ConsulterLigneTempsRequete(
                locataire.locataireId(), utilisateur.acteur(), patientId, Optional.ofNullable(du), Optional.ofNullable(au))));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(reponse);
    }
}
