package ca.vinaitsolution.vinamedic.suivi.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.api.dto.EntreeListeReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.InscriptionUsagerListeDemande;
import ca.vinaitsolution.vinamedic.suivi.api.dto.ModificationUsagerListeDemande;
import ca.vinaitsolution.vinamedic.suivi.api.mappeur.ListesTravailApiMappeur;
import ca.vinaitsolution.vinamedic.suivi.api.traducteur.ListesTravailTraducteur;
import ca.vinaitsolution.vinamedic.suivi.application.commande.InscrireUsagerListeCommande;
import ca.vinaitsolution.vinamedic.suivi.application.commande.ModifierUsagerListeCommande;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.InscrireUsagerListeGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.ModifierUsagerListeGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

/**
 * Ajout, annotation, retrait d'un usager d'une liste (EF-09, CA-2, CA-3). L'ajout crée l'entrée (ou réinscrit un usager retiré) ;
 * la modification exige {@code If-Match} (ADR 0040).
 */
@RestController
@RequestMapping(ListesTravailController.CHEMIN + "/{id}/usagers")
public class EntreesListeTravailController {

    static final String PATIENT_REQUIS = "commun.validation.requis";

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final InscrireUsagerListeGestionnaire inscription;
    private final ModifierUsagerListeGestionnaire modification;

    public EntreesListeTravailController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                         InscrireUsagerListeGestionnaire inscription, ModifierUsagerListeGestionnaire modification) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.inscription = inscription;
        this.modification = modification;
    }

    @PostMapping
    @Operation(operationId = "inscrireUsagerListeTravail", summary = "Ajoute (ou réinscrit) un usager, ou consigne une première décision")
    public ResponseEntity<EntreeListeReponse> inscrire(@PathVariable UUID id, @RequestBody InscriptionUsagerListeDemande demande) {
        UUID patient = Optional.ofNullable(demande.patientId())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("patientId", PATIENT_REQUIS));
        EntreeListeReponse reponse = ListesTravailApiMappeur.entree(inscription.traiter(new InscrireUsagerListeCommande(
                contexte.locataireId(), new ListeTravailId(id), new UsagerRef(patient),
                ListesTravailTraducteur.saisie(demande.annotation(), demande.estRetire()), utilisateur.acteur())));
        return ResponseEntity.status(HttpStatus.CREATED).eTag(VersionTraducteur.etiquette(new VersionAgregat(reponse.version())))
                .body(reponse);
    }

    @PutMapping("/{patientId}")
    @Operation(operationId = "modifierUsagerListeTravail", summary = "Annotation et retrait d'un usager de la liste (If-Match)")
    public ResponseEntity<Void> modifier(@PathVariable UUID id, @PathVariable UUID patientId,
                                         @Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                 description = EditionListeTravailController.DESCRIPTION)
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody ModificationUsagerListeDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        VersionAgregat nouvelle = modification.traiter(new ModifierUsagerListeCommande(contexte.locataireId(), new ListeTravailId(id),
                new UsagerRef(patientId), ListesTravailTraducteur.saisie(demande.annotation(), demande.estRetire()), versionLue,
                utilisateur.acteur()));
        return EditionListeTravailController.etiquette(nouvelle);
    }
}
