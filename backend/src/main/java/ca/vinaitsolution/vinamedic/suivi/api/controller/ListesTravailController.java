package ca.vinaitsolution.vinamedic.suivi.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.api.dto.ListeTravailReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.OptionsListesTravailReponse;
import ca.vinaitsolution.vinamedic.suivi.api.mappeur.ListesTravailApiMappeur;
import ca.vinaitsolution.vinamedic.suivi.api.traducteur.ListesTravailTraducteur;
import ca.vinaitsolution.vinamedic.suivi.application.requete.LireListeTravailRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.LireOptionsListesRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ListerListesTravailRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.LireListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.LireOptionsListesGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ListerListesTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListeTravailIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Listes de travail du tenant visibles de l'utilisateur (VM-09, EF-09) : liste paginée, une liste et son ETag, choix de création. */
@RestController
@RequestMapping(ListesTravailController.CHEMIN)
public class ListesTravailController {

    public static final String CHEMIN = "/api/v1/listes-travail";

    private final ContexteLocataire contexte;
    private final ListerListesTravailGestionnaire liste;
    private final LireListeTravailGestionnaire lecture;
    private final LireOptionsListesGestionnaire options;

    public ListesTravailController(ContexteLocataire contexte, ListerListesTravailGestionnaire liste, LireListeTravailGestionnaire lecture,
                                   LireOptionsListesGestionnaire options) {
        this.contexte = contexte;
        this.liste = liste;
        this.lecture = lecture;
        this.options = options;
    }

    @GetMapping
    @Operation(operationId = "listerListesTravail", summary = "Listes de travail visibles, par nom")
    public PageReponse<ListeTravailReponse> lister(@RequestParam(required = false) Integer page,
                                                   @RequestParam(required = false) Integer taille) {
        return ListesTravailApiMappeur.page(liste.traiter(new ListerListesTravailRequete(contexte.locataireId(),
                ListesTravailTraducteur.pagination(page, taille))), ListesTravailApiMappeur::liste);
    }

    @GetMapping("/options")
    @Operation(operationId = "lireOptionsListesTravail", summary = "Unités et spécialités proposées à la création d'une liste")
    public OptionsListesTravailReponse options() {
        return ListesTravailApiMappeur.options(options.traiter(new LireOptionsListesRequete(contexte.locataireId())));
    }

    @GetMapping("/{id}")
    @Operation(operationId = "lireListeTravail", summary = "Une liste de travail et sa version courante (ETag)")
    public ResponseEntity<ListeTravailReponse> lire(@PathVariable UUID id) {
        ListeTravailReponse reponse = lecture.traiter(new LireListeTravailRequete(contexte.locataireId(), new ListeTravailId(id)))
                .map(ListesTravailApiMappeur::liste).orElseThrow(ListeTravailIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(reponse.version()))).body(reponse);
    }
}
