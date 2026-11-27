package ca.vinaitsolution.vinamedic.integration.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.integration.api.dto.ConnecteurReponse;
import ca.vinaitsolution.vinamedic.integration.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinamedic.integration.api.dto.NouveauConnecteurDemande;
import ca.vinaitsolution.vinamedic.integration.api.mappeur.IntegrationMappeur;
import ca.vinaitsolution.vinamedic.integration.application.commande.ChangerEtatConnecteurCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.CreerConnecteurCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.ChangerEtatConnecteurGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.CreerConnecteurGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.requete.ListerConnecteursRequete;
import ca.vinaitsolution.vinamedic.integration.application.requete.gestionnaire.ListerConnecteursGestionnaire;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ConnecteurId;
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

/** Connecteurs du tenant : liste, création, désactivation et réactivation (ST-01, UI-29). */
@RestController
@RequestMapping(ConnecteurController.CHEMIN)
public class ConnecteurController {

    static final String CHEMIN = "/api/v1/integration/connecteurs";

    private final ContexteLocataire contexte;
    private final CreerConnecteurGestionnaire creation;
    private final ChangerEtatConnecteurGestionnaire etat;
    private final ListerConnecteursGestionnaire liste;

    public ConnecteurController(ContexteLocataire contexte, CreerConnecteurGestionnaire creation,
                                ChangerEtatConnecteurGestionnaire etat, ListerConnecteursGestionnaire liste) {
        this.contexte = contexte;
        this.creation = creation;
        this.etat = etat;
        this.liste = liste;
    }

    @GetMapping
    @ReferentielBorne
    public List<ConnecteurReponse> lister() {
        return liste.traiter(new ListerConnecteursRequete(contexte.locataireId())).stream()
                .map(IntegrationMappeur::connecteur).toList();
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> creer(@RequestBody NouveauConnecteurDemande demande) {
        ConnecteurId id = creation.traiter(new CreerConnecteurCommande(contexte.locataireId(), demande.code(), demande.nom(),
                IntegrationMappeur.configuration(demande)));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }

    @PostMapping("/{id}/desactivation")
    public ResponseEntity<Void> desactiver(@PathVariable UUID id) {
        etat.traiter(new ChangerEtatConnecteurCommande(contexte.locataireId(), new ConnecteurId(id), false));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reactivation")
    public ResponseEntity<Void> reactiver(@PathVariable UUID id) {
        etat.traiter(new ChangerEtatConnecteurCommande(contexte.locataireId(), new ConnecteurId(id), true));
        return ResponseEntity.noContent().build();
    }
}
