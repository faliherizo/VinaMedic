package ca.vinaitsolution.vinamedic.pharmacie.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.traducteur.VersionTraducteur;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.DesignationPharmacieDemande;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.ParametresPharmacieReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.mappeur.PharmacieMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.DesignerParametresPharmacieCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.DesignerParametresPharmacieGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.LireParametresPharmacieRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.LireParametresPharmacieGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * Paramètres de la pharmacie du tenant : catalogues désignés pour les voies et les unités (VM-01, ADR 0041), sous le verrou
 * optimiste commun (ADR 0040) : la lecture rend {@code ETag}, le remplacement exige {@code If-Match}.
 */
@RestController
@RequestMapping("/api/v1/pharmacie/parametres")
public class ParametresPharmacieController {

    private final ContexteLocataire contexte;
    private final ContexteUtilisateur utilisateur;
    private final LireParametresPharmacieGestionnaire lecture;
    private final DesignerParametresPharmacieGestionnaire designation;

    public ParametresPharmacieController(ContexteLocataire contexte, ContexteUtilisateur utilisateur,
                                         LireParametresPharmacieGestionnaire lecture,
                                         DesignerParametresPharmacieGestionnaire designation) {
        this.contexte = contexte;
        this.utilisateur = utilisateur;
        this.lecture = lecture;
        this.designation = designation;
    }

    @GetMapping
    @Operation(operationId = "lireParametresPharmacie")
    public ResponseEntity<ParametresPharmacieReponse> lire() {
        ParametresPharmacieReponse parametres = PharmacieMappeur.parametres(lecture.traiter(
                new LireParametresPharmacieRequete(contexte.locataireId())));
        return ResponseEntity.ok().eTag(VersionTraducteur.etiquette(new VersionAgregat(parametres.version()))).body(parametres);
    }

    @PutMapping
    @Operation(operationId = "designerParametresPharmacie", summary = "Catalogues désignés, sur la version lue (If-Match)")
    public ResponseEntity<Void> designer(@Parameter(in = ParameterIn.HEADER, name = VersionTraducteur.SI_CORRESPOND, required = true,
                                                 description = "Version lue (ETag), étiquette forte : \"3\"")
                                         // Exigé par le contrat ; facultatif pour Spring afin que son absence soit un 428 métier.
                                         @RequestHeader(name = VersionTraducteur.SI_CORRESPOND, required = false) String siCorrespond,
                                         @RequestBody DesignationPharmacieDemande demande) {
        VersionAgregat versionLue = VersionTraducteur.versionLue(Optional.ofNullable(siCorrespond));
        VersionAgregat nouvelle = designation.traiter(new DesignerParametresPharmacieCommande(contexte.locataireId(),
                Optional.ofNullable(demande.catalogueVoiesId()), Optional.ofNullable(demande.catalogueUnitesId()), versionLue,
                utilisateur.acteur()));
        return ResponseEntity.noContent().header(HttpHeaders.ETAG, VersionTraducteur.etiquette(nouvelle)).build();
    }
}
