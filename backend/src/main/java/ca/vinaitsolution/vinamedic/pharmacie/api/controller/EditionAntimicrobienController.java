package ca.vinaitsolution.vinamedic.pharmacie.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.AntimicrobienReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.ModificationAntimicrobienDemande;
import ca.vinaitsolution.vinamedic.pharmacie.api.mappeur.PharmacieMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.ModifierAntimicrobienCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.ModifierAntimicrobienGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.LireAntimicrobienRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.LireAntimicrobienGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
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
 * Un antimicrobien et la modification de sa description sous le verrou optimiste commun (EF-03, ADR 0040) : la lecture rend
 * {@code ETag}, la modification exige {@code If-Match} ; 428 sans version, 409 nommant l'auteur si la version lue est dépassée.
 */
@RestController
@RequestMapping(AntimicrobienController.CHEMIN + "/{id}")
public class EditionAntimicrobienController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireAntimicrobienGestionnaire lecture;
    private final ModifierAntimicrobienGestionnaire modification;

    public EditionAntimicrobienController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                          LireAntimicrobienGestionnaire lecture, ModifierAntimicrobienGestionnaire modification) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.modification = modification;
    }

    @GetMapping
    @Operation(operationId = "lireAntimicrobien", summary = "Antimicrobien et sa version courante (ETag)")
    public ResponseEntity<AntimicrobienReponse> lire(@PathVariable UUID id) {
        AntimicrobienReponse antimicrobien = lecture.traiter(new LireAntimicrobienRequete(contexte.locataireId(),
                new AntimicrobienId(id))).map(PharmacieMappeur::antimicrobien).orElseThrow(AntimicrobienIntrouvable::new);
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(antimicrobien.version()))).body(antimicrobien);
    }

    @PutMapping
    @Operation(operationId = "modifierAntimicrobien", summary = "Description d'un antimicrobien, sur la version lue (If-Match)")
    public ResponseEntity<Void> modifier(@PathVariable UUID id,
                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                 description = "Version lue (ETag), étiquette forte : \"3\"")
                                         // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody ModificationAntimicrobienDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        VersionAgregat nouvelle = modification.traiter(new ModifierAntimicrobienCommande(contexte.locataireId(),
                new AntimicrobienId(id), demande.libelles(), demande.abreviation(), demande.codeAtc(), versionLue,
                utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
