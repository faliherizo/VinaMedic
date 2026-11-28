package ca.vinaitsolution.vinamedic.decision.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.api.dto.NouvelleRegleDemande;
import ca.vinaitsolution.vinamedic.decision.api.dto.RegleCreeeReponse;
import ca.vinaitsolution.vinamedic.decision.api.mappeur.DecisionMappeur;
import ca.vinaitsolution.vinamedic.decision.application.commande.CreerRegleCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.CreerRegleGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/** Nouvelle règle de dépistage et son premier brouillon (EF-23) : 201, emplacement et version initiale ({@code ETag}). */
@RestController
public class CreationRegleController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final CreerRegleGestionnaire creation;

    public CreationRegleController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, CreerRegleGestionnaire creation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.creation = creation;
    }

    @PostMapping(ReglesDepistageController.CHEMIN)
    @Operation(operationId = "creerRegleDepistage", summary = "Nouvelle règle et son premier brouillon")
    public ResponseEntity<RegleCreeeReponse> creer(@RequestBody NouvelleRegleDemande demande) {
        RegleId id = creation.traiter(new CreerRegleCommande(contexte.locataireId(), demande.code(), demande.libelles(),
                DecisionMappeur.contenu(demande), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(ReglesDepistageController.CHEMIN + "/" + id.valeur()))
                .eTag(VersionTraducteur.etiquette(VersionAgregat.INITIALE)).body(new RegleCreeeReponse(id.valeur()));
    }
}
