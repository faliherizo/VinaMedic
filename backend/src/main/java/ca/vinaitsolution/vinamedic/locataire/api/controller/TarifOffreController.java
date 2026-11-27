package ca.vinaitsolution.vinamedic.locataire.api.controller;

import ca.vinaitsolution.vinamedic.locataire.api.dto.TarifDemande;
import ca.vinaitsolution.vinamedic.locataire.application.commande.DefinirTarifOffreCommande;
import ca.vinaitsolution.vinamedic.locataire.application.commande.gestionnaire.DefinirTarifOffreGestionnaire;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.OffreId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Tarif d'une offre (MT-10 c, règle 1). */
@RestController
@RequestMapping(OffreController.CHEMIN + "/{id}/tarif")
public class TarifOffreController {

    private final DefinirTarifOffreGestionnaire definition;

    public TarifOffreController(DefinirTarifOffreGestionnaire definition) {
        this.definition = definition;
    }

    @PostMapping
    public ResponseEntity<Void> definir(@PathVariable UUID id, @RequestBody TarifDemande demande) {
        definition.traiter(new DefinirTarifOffreCommande(new OffreId(id), demande.abonnement(), demande.licenceEnSus(), demande.modules()));
        return ResponseEntity.noContent().build();
    }
}
