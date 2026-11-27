package ca.vinaitsolution.vinamedic.locataire.api.controller;

import ca.vinaitsolution.vinamedic.locataire.api.dto.IdentifiantReponse;
import ca.vinaitsolution.vinamedic.locataire.api.dto.TaxeDemande;
import ca.vinaitsolution.vinamedic.locataire.api.dto.TaxeReponse;
import ca.vinaitsolution.vinamedic.locataire.api.mappeur.FacturationApiMappeur;
import ca.vinaitsolution.vinamedic.locataire.application.commande.CreerTaxeCommande;
import ca.vinaitsolution.vinamedic.locataire.application.commande.ModifierTaxeCommande;
import ca.vinaitsolution.vinamedic.locataire.application.commande.gestionnaire.CreerTaxeGestionnaire;
import ca.vinaitsolution.vinamedic.locataire.application.commande.gestionnaire.ModifierTaxeGestionnaire;
import ca.vinaitsolution.vinamedic.locataire.application.requete.ListerTaxesRequete;
import ca.vinaitsolution.vinamedic.locataire.application.requete.gestionnaire.ListerTaxesGestionnaire;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.TaxeId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/** Taxes de la plateforme (MT-10 c, règle 2) : liste, ajout, modification. */
@RestController
@RequestMapping(TaxeController.CHEMIN)
public class TaxeController {

    static final String CHEMIN = "/api/v1/plateforme/taxes";

    private final ListerTaxesGestionnaire liste;
    private final CreerTaxeGestionnaire creation;
    private final ModifierTaxeGestionnaire modification;

    public TaxeController(ListerTaxesGestionnaire liste, CreerTaxeGestionnaire creation, ModifierTaxeGestionnaire modification) {
        this.liste = liste;
        this.creation = creation;
        this.modification = modification;
    }

    @GetMapping
    public List<TaxeReponse> lister() {
        return liste.traiter(new ListerTaxesRequete()).stream().map(FacturationApiMappeur::reponse).toList();
    }

    @PostMapping
    public ResponseEntity<IdentifiantReponse> creer(@RequestBody TaxeDemande demande) {
        TaxeId id = creation.traiter(new CreerTaxeCommande(demande.code(), FacturationApiMappeur.contenu(demande)));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantReponse(id.valeur()));
    }

    @PostMapping("/{id}")
    public ResponseEntity<Void> modifier(@PathVariable UUID id, @RequestBody TaxeDemande demande) {
        modification.traiter(new ModifierTaxeCommande(new TaxeId(id), FacturationApiMappeur.contenu(demande)));
        return ResponseEntity.noContent().build();
    }
}
