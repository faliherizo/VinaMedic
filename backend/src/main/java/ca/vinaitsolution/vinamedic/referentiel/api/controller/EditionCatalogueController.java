package ca.vinaitsolution.vinamedic.referentiel.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.referentiel.api.dto.CatalogueReponse;
import ca.vinaitsolution.vinamedic.referentiel.api.dto.ModificationCatalogueDemande;
import ca.vinaitsolution.vinamedic.referentiel.api.mappeur.CatalogueMappeur;
import ca.vinaitsolution.vinamedic.referentiel.application.commande.ModifierCatalogueCommande;
import ca.vinaitsolution.vinamedic.referentiel.application.commande.gestionnaire.ModifierCatalogueGestionnaire;
import ca.vinaitsolution.vinamedic.referentiel.application.requete.LireCatalogueRequete;
import ca.vinaitsolution.vinamedic.referentiel.application.requete.gestionnaire.LireCatalogueGestionnaire;
import ca.vinaitsolution.vinamedic.referentiel.domaine.exception.CatalogueIntrouvable;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Un catalogue et la modification de ses libellés (MT-04 bis) sous verrou optimiste (EF-03, ADR 0040) : la lecture rend
 * {@code ETag}, la modification exige {@code If-Match} ; 428 sans version, 409 nommant l'auteur si la version lue est dépassée.
 */
@RestController
@RequestMapping(CatalogueController.CHEMIN + "/{id}")
public class EditionCatalogueController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireCatalogueGestionnaire lecture;
    private final ModifierCatalogueGestionnaire modification;

    public EditionCatalogueController(ContexteLocataire contexte, ContexteUtilisateur utilisateur, LireCatalogueGestionnaire lecture,
                                      ModifierCatalogueGestionnaire modification) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.modification = modification;
    }

    @GetMapping
    public ResponseEntity<CatalogueReponse> lire(@PathVariable UUID id) {
        CatalogueReponse catalogue = lecture.traiter(new LireCatalogueRequete(contexte.locataireId(), new CatalogueId(id)))
                .map(CatalogueMappeur::catalogue).orElseThrow(CatalogueIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(catalogue.version()))).body(catalogue);
    }

    @PutMapping
    public ResponseEntity<Void> modifier(@PathVariable UUID id,
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody ModificationCatalogueDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        VersionAgregat nouvelle = modification.traiter(new ModifierCatalogueCommande(contexte.locataireId(), new CatalogueId(id),
                demande.libelles(), versionLue, utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
