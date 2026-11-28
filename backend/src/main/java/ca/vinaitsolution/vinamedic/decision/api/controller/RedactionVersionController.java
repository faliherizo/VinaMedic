package ca.vinaitsolution.vinamedic.decision.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.api.dto.VersionRedigeeReponse;
import ca.vinaitsolution.vinamedic.decision.api.dto.VersionRegleDemande;
import ca.vinaitsolution.vinamedic.decision.api.mappeur.DecisionMappeur;
import ca.vinaitsolution.vinamedic.decision.application.commande.RedigerVersionCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.RedigerVersionGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.vue.VersionRedigeeVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;

/** Nouveau brouillon d'une règle (EF-23 : un seuil modifié par l'écran), sur la version lue (ADR 0040). */
@RestController
public class RedactionVersionController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final RedigerVersionGestionnaire redaction;

    public RedactionVersionController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                      RedigerVersionGestionnaire redaction) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.redaction = redaction;
    }

    @PostMapping(ReglesDepistageController.CHEMIN + "/{id}/versions")
    @Operation(operationId = "redigerVersionRegle", summary = "Nouveau brouillon de la règle (If-Match)")
    public ResponseEntity<VersionRedigeeReponse> rediger(@PathVariable UUID id,
                                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND,
                                                                 required = true, description = VersionsRegleController.DESCRIPTION)
                                                         // Exigé par le contrat ; facultatif pour Spring : son absence est un 428 métier.
                                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false)
                                                         String siCorrespond,
                                                         @RequestBody VersionRegleDemande demande) {
        VersionRedigeeVue redigee = redaction.traiter(new RedigerVersionCommande(contexte.locataireId(), new RegleId(id),
                DecisionMappeur.contenu(demande), VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond)),
                utilisateur.acteur()));
        return ResponseEntity.created(URI.create(ReglesDepistageController.CHEMIN + "/" + id))
                .eTag(VersionTraducteur.etiquette(new VersionAgregat(redigee.version())))
                .body(new VersionRedigeeReponse(redigee.numero()));
    }
}
