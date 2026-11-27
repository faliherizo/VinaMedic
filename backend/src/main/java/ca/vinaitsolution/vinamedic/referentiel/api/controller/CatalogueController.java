package ca.vinaitsolution.vinamedic.referentiel.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.referentiel.api.dto.CatalogueReponse;
import ca.vinaitsolution.vinamedic.referentiel.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinamedic.referentiel.api.dto.NouveauCatalogueDemande;
import ca.vinaitsolution.vinamedic.referentiel.api.mappeur.CatalogueMappeur;
import ca.vinaitsolution.vinamedic.referentiel.application.commande.CreerCatalogueCommande;
import ca.vinaitsolution.vinamedic.referentiel.application.commande.gestionnaire.CreerCatalogueGestionnaire;
import ca.vinaitsolution.vinamedic.referentiel.application.requete.ListerCataloguesRequete;
import ca.vinaitsolution.vinamedic.referentiel.application.requete.gestionnaire.ListerCataloguesGestionnaire;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Catalogues du tenant (MT-04) : liste et création ; lecture et modification d'un catalogue dans {@link EditionCatalogueController}. */
@RestController
@RequestMapping(CatalogueController.CHEMIN)
public class CatalogueController {

    static final String CHEMIN = "/api/v1/referentiels/catalogues";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final CreerCatalogueGestionnaire creation;
    private final ListerCataloguesGestionnaire liste;

    public CatalogueController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, CreerCatalogueGestionnaire creation,
                               ListerCataloguesGestionnaire liste) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.creation = creation;
        this.liste = liste;
    }

    @GetMapping
    @ReferentielBorne
    public List<CatalogueReponse> lister() {
        return liste.traiter(new ListerCataloguesRequete(contexte.locataireId())).stream()
                .map(CatalogueMappeur::catalogue).toList();
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> creer(@RequestBody NouveauCatalogueDemande demande) {
        CatalogueId id = creation.traiter(new CreerCatalogueCommande(contexte.locataireId(), demande.code(),
                demande.libelles(), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }
}
