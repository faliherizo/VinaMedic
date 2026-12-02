package ca.vinaitsolution.vinamedic.rapport.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.rapport.api.dto.ModeleRapportDemande;
import ca.vinaitsolution.vinamedic.rapport.api.dto.ModeleRapportReponse;
import ca.vinaitsolution.vinamedic.rapport.api.mappeur.RapportMappeur;
import ca.vinaitsolution.vinamedic.rapport.application.commande.CreerModeleRapportCommande;
import ca.vinaitsolution.vinamedic.rapport.application.commande.gestionnaire.CreerModeleRapportGestionnaire;
import ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire.ListerModelesRapportGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Rapports préconfigurés du tenant (VM-15, EF-05) : liste et création. */
@RestController
public class ModelesRapportController {

    static final String CHEMIN = "/api/v1/rapport/modeles";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final ListerModelesRapportGestionnaire liste;
    private final CreerModeleRapportGestionnaire creation;

    public ModelesRapportController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, ListerModelesRapportGestionnaire liste,
                                    CreerModeleRapportGestionnaire creation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.liste = liste;
        this.creation = creation;
    }

    @GetMapping(CHEMIN)
    @Operation(operationId = "listerModelesRapport", summary = "Rapports préconfigurés du tenant, par code (au plus 200)")
    public List<ModeleRapportReponse> lister() {
        return liste.traiter(contexte.locataireId()).stream().map(RapportMappeur::modele).toList();
    }

    @PostMapping(CHEMIN)
    @Operation(operationId = "creerModeleRapport", summary = "Créer un rapport préconfiguré")
    public ResponseEntity<Void> creer(@RequestBody ModeleRapportDemande demande) {
        CreerModeleRapportGestionnaire.Cree cree = creation.traiter(new CreerModeleRapportCommande(contexte.locataireId(), demande.code(),
                demande.libelles(), RapportMappeur.saisie(demande), utilisateur.acteur()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + cree.id().valeur())).eTag(VersionTraducteur.etiquette(cree.version())).build();
    }
}
