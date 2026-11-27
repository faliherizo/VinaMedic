package ca.vinaitsolution.vinamedic.pharmacie.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.AntimicrobienCreeReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.AntimicrobienReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.NouvelAntimicrobienDemande;
import ca.vinaitsolution.vinamedic.pharmacie.api.mappeur.PharmacieMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.CreerAntimicrobienCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.CreerAntimicrobienGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.ListerAntimicrobiensRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.ListerAntimicrobiensGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/** Référentiel des antimicrobiens (VM-01) : liste paginée (version de chacun comprise) et ajout. */
@RestController
@RequestMapping(AntimicrobienController.CHEMIN)
public class AntimicrobienController {

    static final String CHEMIN = "/api/v1/pharmacie/antimicrobiens";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ListerAntimicrobiensGestionnaire liste;
    private final CreerAntimicrobienGestionnaire creation;

    public AntimicrobienController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ListerAntimicrobiensGestionnaire liste,
                                   CreerAntimicrobienGestionnaire creation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.liste = liste;
        this.creation = creation;
    }

    @GetMapping
    @Operation(operationId = "listerAntimicrobiens")
    public PageReponse<AntimicrobienReponse> lister(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return PharmacieMappeur.antimicrobiens(liste.traiter(new ListerAntimicrobiensRequete(contexte.locataireId(),
                new Pagination(page, taille))));
    }

    @PostMapping
    @Operation(operationId = "creerAntimicrobien")
    public ResponseEntity<AntimicrobienCreeReponse> creer(@RequestBody NouvelAntimicrobienDemande demande) {
        AntimicrobienId id = creation.traiter(new CreerAntimicrobienCommande(contexte.locataireId(), demande.code(),
                demande.libelles(), demande.abreviation(), demande.codeAtc(), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new AntimicrobienCreeReponse(id.valeur()));
    }
}
