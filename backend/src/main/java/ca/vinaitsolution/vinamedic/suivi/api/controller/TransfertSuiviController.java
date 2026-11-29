package ca.vinaitsolution.vinamedic.suivi.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.api.dto.DestinataireSuiviDemande;
import ca.vinaitsolution.vinamedic.suivi.application.commande.PrendreEnChargeSuiviCommande;
import ca.vinaitsolution.vinamedic.suivi.application.commande.TransfererSuiviCommande;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.PrendreEnChargeSuiviGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.TransfererSuiviGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Prise en charge et transfert du suivi d'un usager (EF-17, CA-7), journalisés dans la transaction ; le transfert exige
 * {@code If-Match} (ADR 0040).
 */
@RestController
public class TransfertSuiviController {

    static final String DESTINATAIRE_REQUIS = "commun.validation.requis";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final PrendreEnChargeSuiviGestionnaire priseEnCharge;
    private final TransfererSuiviGestionnaire transfert;

    public TransfertSuiviController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                    PrendreEnChargeSuiviGestionnaire priseEnCharge, TransfererSuiviGestionnaire transfert) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.priseEnCharge = priseEnCharge;
        this.transfert = transfert;
    }

    @PostMapping(SuiviUsagerController.CHEMIN)
    @Operation(operationId = "prendreEnChargeSuiviUsager", summary = "Prise en charge du suivi (soi-même, ou une personne habilitée)")
    public ResponseEntity<Void> prendreEnCharge(@PathVariable UUID id, @RequestBody(required = false) DestinataireSuiviDemande demande) {
        VersionAgregat version = priseEnCharge.traiter(new PrendreEnChargeSuiviCommande(contexte.locataireId(), new UsagerRef(id),
                Optional.ofNullable(demande).map(DestinataireSuiviDemande::destinataireId).map(UUID::toString),
                utilisateur.acteur()));
        return ResponseEntity.status(HttpStatus.CREATED).eTag(VersionTraducteur.etiquette(version)).build();
    }

    @PutMapping(SuiviUsagerController.CHEMIN)
    @Operation(operationId = "transfererSuiviUsager", summary = "Transfert du suivi à une autre personne habilitée (If-Match)")
    public ResponseEntity<Void> transferer(@PathVariable UUID id,
                                           @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                   description = EditionListeTravailController.DESCRIPTION)
                                           @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                           @RequestBody DestinataireSuiviDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        UUID destinataire = Optional.ofNullable(demande.destinataireId())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("destinataireId", DESTINATAIRE_REQUIS));
        VersionAgregat nouvelle = transfert.traiter(new TransfererSuiviCommande(contexte.locataireId(), new UsagerRef(id),
                destinataire.toString(), versionLue, utilisateur.acteur()));
        return EditionListeTravailController.etiquette(nouvelle);
    }
}
