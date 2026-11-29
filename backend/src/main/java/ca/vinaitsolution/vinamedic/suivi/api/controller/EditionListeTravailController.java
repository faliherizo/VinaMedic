package ca.vinaitsolution.vinamedic.suivi.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.api.dto.ListeTravailReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.NouvelleListeTravailDemande;
import ca.vinaitsolution.vinamedic.suivi.api.dto.RenommageListeTravailDemande;
import ca.vinaitsolution.vinamedic.suivi.api.mappeur.ListesTravailApiMappeur;
import ca.vinaitsolution.vinamedic.suivi.api.traducteur.ListesTravailTraducteur;
import ca.vinaitsolution.vinamedic.suivi.application.commande.CreerListeTravailCommande;
import ca.vinaitsolution.vinamedic.suivi.application.commande.RenommerListeTravailCommande;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.CreerListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.RenommerListeTravailGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.NomListe;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Création et renommage d'une liste de travail (VM-09, CA-1) ; le renommage exige {@code If-Match} (ADR 0040). */
@RestController
@RequestMapping(ListesTravailController.CHEMIN)
public class EditionListeTravailController {

    static final String DESCRIPTION = "Version lue (ETag), étiquette forte : \"3\"";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final CreerListeTravailGestionnaire creation;
    private final RenommerListeTravailGestionnaire renommage;

    public EditionListeTravailController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                         CreerListeTravailGestionnaire creation, RenommerListeTravailGestionnaire renommage) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.creation = creation;
        this.renommage = renommage;
    }

    @PostMapping
    @Operation(operationId = "creerListeTravail", summary = "Nouvelle liste de travail (unité, spécialité ou personnelle)")
    public ResponseEntity<ListeTravailReponse> creer(@RequestBody NouvelleListeTravailDemande demande) {
        ListeTravailReponse reponse = ListesTravailApiMappeur.liste(creation.traiter(new CreerListeTravailCommande(contexte.locataireId(),
                new NomListe(Objects.requireNonNullElse(demande.nom(), "")), ListesTravailTraducteur.portee(demande),
                utilisateur.acteur())));
        return ResponseEntity.created(URI.create(ListesTravailController.CHEMIN + "/" + reponse.id()))
                .eTag(VersionTraducteur.etiquette(new VersionAgregat(reponse.version()))).body(reponse);
    }

    @PutMapping("/{id}")
    @Operation(operationId = "renommerListeTravail", summary = "Nouveau nom de la liste (If-Match)")
    public ResponseEntity<Void> renommer(@PathVariable UUID id,
                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                 description = DESCRIPTION)
                                         // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody RenommageListeTravailDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        VersionAgregat nouvelle = renommage.traiter(new RenommerListeTravailCommande(contexte.locataireId(), new ListeTravailId(id),
                new NomListe(Objects.requireNonNullElse(demande.nom(), "")), versionLue, utilisateur.acteur()));
        return etiquette(nouvelle);
    }

    static ResponseEntity<Void> etiquette(VersionAgregat version) {
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(version)).build();
    }
}
