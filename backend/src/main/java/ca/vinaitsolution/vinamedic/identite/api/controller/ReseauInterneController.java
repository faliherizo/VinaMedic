package ca.vinaitsolution.vinamedic.identite.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.identite.api.dto.IdentifiantCreeReponse;
import ca.vinaitsolution.vinamedic.identite.api.dto.NouvellePlageDemande;
import ca.vinaitsolution.vinamedic.identite.api.dto.PlageReseauReponse;
import ca.vinaitsolution.vinamedic.identite.api.mappeur.AnnuaireMappeur;
import ca.vinaitsolution.vinamedic.identite.application.commande.AjouterPlageCommande;
import ca.vinaitsolution.vinamedic.identite.application.commande.RetirerPlageCommande;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.AjouterPlageGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.RetirerPlageGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.requete.ListerPlagesRequete;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.ListerPlagesGestionnaire;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.PlageReseauId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

/** Plages réseau internes de l'établissement (EF-33, ADR 0045) : hors de celles-ci, le second facteur est exigé. */
@RestController
@RequestMapping(ReseauInterneController.CHEMIN)
public class ReseauInterneController {

    static final String CHEMIN = RoleController.ACCES + "/reseaux-internes";

    private final ContexteLocataire contexte;
    private final ListerPlagesGestionnaire liste;
    private final AjouterPlageGestionnaire ajout;
    private final RetirerPlageGestionnaire retrait;

    public ReseauInterneController(ContexteLocataire contexte, ListerPlagesGestionnaire liste, AjouterPlageGestionnaire ajout,
                                   RetirerPlageGestionnaire retrait) {
        this.contexte = contexte;
        this.liste = liste;
        this.ajout = ajout;
        this.retrait = retrait;
    }

    @GetMapping
    public PageReponse<PlageReseauReponse> lister(@RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "" + Pagination.TAILLE_PAR_DEFAUT) int taille) {
        return AnnuaireMappeur.plages(liste.traiter(new ListerPlagesRequete(contexte.locataireId(), new Pagination(page, taille))));
    }

    @PostMapping
    public ResponseEntity<IdentifiantCreeReponse> ajouter(@RequestBody NouvellePlageDemande demande) {
        PlageReseauId id = ajout.traiter(new AjouterPlageCommande(contexte.locataireId(), demande.plage(), demande.libelle()));
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id.valeur())).body(new IdentifiantCreeReponse(id.valeur()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> retirer(@PathVariable UUID id) {
        retrait.traiter(new RetirerPlageCommande(contexte.locataireId(), new PlageReseauId(id)));
        return ResponseEntity.noContent().build();
    }
}
