package ca.vinaitsolution.vinamedic.referentiel.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.referentiel.api.dto.CatalogueReponse;
import ca.vinaitsolution.vinamedic.referentiel.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinamedic.referentiel.api.dto.ModificationCatalogueDemande;
import ca.vinaitsolution.vinamedic.referentiel.api.dto.NouveauCatalogueDemande;
import ca.vinaitsolution.vinamedic.referentiel.api.mappeur.CatalogueMappeur;
import ca.vinaitsolution.vinamedic.referentiel.application.commande.CreerCatalogueCommande;
import ca.vinaitsolution.vinamedic.referentiel.application.commande.ModifierCatalogueCommande;
import ca.vinaitsolution.vinamedic.referentiel.application.commande.gestionnaire.CreerCatalogueGestionnaire;
import ca.vinaitsolution.vinamedic.referentiel.application.commande.gestionnaire.ModifierCatalogueGestionnaire;
import ca.vinaitsolution.vinamedic.referentiel.application.requete.ListerCataloguesRequete;
import ca.vinaitsolution.vinamedic.referentiel.application.requete.gestionnaire.ListerCataloguesGestionnaire;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/** Catalogues du tenant (MT-04) : liste, création et modification des libellés (MT-04 bis). */
@RestController
@RequestMapping(CatalogueController.CHEMIN)
public class CatalogueController {

    static final String CHEMIN = "/api/v1/referentiels/catalogues";

    private final ContexteLocataire contexte;
    private final CreerCatalogueGestionnaire creation;
    private final ModifierCatalogueGestionnaire modification;
    private final ListerCataloguesGestionnaire liste;

    public CatalogueController(ContexteLocataire contexte, CreerCatalogueGestionnaire creation,
                               ModifierCatalogueGestionnaire modification, ListerCataloguesGestionnaire liste) {
        this.contexte = contexte;
        this.creation = creation;
        this.modification = modification;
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
                demande.libelles()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> modifierCatalogue(@PathVariable UUID id, @RequestBody ModificationCatalogueDemande demande) {
        modification.traiter(new ModifierCatalogueCommande(contexte.locataireId(), new CatalogueId(id), demande.libelles()));
        return ResponseEntity.noContent().build();
    }
}
