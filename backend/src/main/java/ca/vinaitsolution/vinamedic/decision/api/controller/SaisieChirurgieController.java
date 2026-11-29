package ca.vinaitsolution.vinamedic.decision.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.api.dto.ChirurgieSaisieReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.SaisieChirurgieDemande;
import ca.vinaitsolution.vinamedic.decision.application.commande.SaisirChirurgieCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.SaisirChirurgieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/** Saisie d'un cas chirurgical (EF-28, ADR 0051) : 201, emplacement et version initiale ; l'usager est réinscrit au dépistage. */
@RestController
public class SaisieChirurgieController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final SaisirChirurgieGestionnaire saisie;

    public SaisieChirurgieController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, SaisirChirurgieGestionnaire saisie) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.saisie = saisie;
    }

    @PostMapping(ChirurgiesController.CHEMIN)
    @Operation(operationId = "saisirChirurgie", summary = "Saisie d'un cas chirurgical ; l'usager est réinscrit au dépistage")
    public ResponseEntity<ChirurgieSaisieReponse> saisir(@RequestBody SaisieChirurgieDemande demande) {
        ChirurgieId id = saisie.traiter(new SaisirChirurgieCommande(contexte.locataireId(), demande.patientId(),
                demande.typeChirurgie(), demande.incisionLe(), demande.finLe(), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(ChirurgiesController.CHEMIN + "/" + id.valeur()))
                .eTag(VersionTraducteur.etiquette(VersionAgregat.INITIALE)).body(new ChirurgieSaisieReponse(id.valeur()));
    }
}
