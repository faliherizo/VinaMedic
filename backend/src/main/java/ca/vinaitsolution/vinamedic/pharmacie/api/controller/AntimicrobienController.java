package ca.vinaitsolution.vinamedic.pharmacie.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.AntimicrobienCreeReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.AntimicrobienReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.ModificationAntimicrobienDemande;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.NouvelAntimicrobienDemande;
import ca.vinaitsolution.vinamedic.pharmacie.api.mappeur.PharmacieMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.CreerAntimicrobienCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.ModifierAntimicrobienCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.CreerAntimicrobienGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.ModifierAntimicrobienGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.ListerAntimicrobiensRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.ListerAntimicrobiensGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

/** Référentiel des antimicrobiens (VM-01) : liste paginée, ajout, modification de la description. */
@RestController
@RequestMapping(AntimicrobienController.CHEMIN)
public class AntimicrobienController {

    static final String CHEMIN = "/api/v1/pharmacie/antimicrobiens";

    private final ContexteLocataire contexte;
    private final ListerAntimicrobiensGestionnaire liste;
    private final CreerAntimicrobienGestionnaire creation;
    private final ModifierAntimicrobienGestionnaire modification;

    public AntimicrobienController(ContexteLocataire contexte, ListerAntimicrobiensGestionnaire liste,
                                   CreerAntimicrobienGestionnaire creation, ModifierAntimicrobienGestionnaire modification) {
        this.contexte = contexte;
        this.liste = liste;
        this.creation = creation;
        this.modification = modification;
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
                demande.libelles(), demande.abreviation(), demande.codeAtc()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new AntimicrobienCreeReponse(id.valeur()));
    }

    @PutMapping("/{id}")
    @Operation(operationId = "modifierAntimicrobien")
    public ResponseEntity<Void> modifier(@PathVariable UUID id, @RequestBody ModificationAntimicrobienDemande demande) {
        modification.traiter(new ModifierAntimicrobienCommande(contexte.locataireId(), new AntimicrobienId(id),
                demande.libelles(), demande.abreviation(), demande.codeAtc()));
        return ResponseEntity.noContent().build();
    }
}
