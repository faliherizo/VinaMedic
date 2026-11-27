package ca.vinaitsolution.vinamedic.pharmacie.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.DesignationPharmacieDemande;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.ParametresPharmacieReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.mappeur.PharmacieMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.DesignerParametresPharmacieCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.DesignerParametresPharmacieGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.LireParametresPharmacieRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.LireParametresPharmacieGestionnaire;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/** Paramètres de la pharmacie du tenant : catalogues désignés pour les voies et les unités (VM-01, ADR 0041). */
@RestController
@RequestMapping("/api/v1/pharmacie/parametres")
public class ParametresPharmacieController {

    private final ContexteLocataire contexte;
    private final LireParametresPharmacieGestionnaire lecture;
    private final DesignerParametresPharmacieGestionnaire designation;

    public ParametresPharmacieController(ContexteLocataire contexte, LireParametresPharmacieGestionnaire lecture,
                                         DesignerParametresPharmacieGestionnaire designation) {
        this.contexte = contexte;
        this.lecture = lecture;
        this.designation = designation;
    }

    @GetMapping
    @Operation(operationId = "lireParametresPharmacie")
    public ParametresPharmacieReponse lire() {
        return PharmacieMappeur.parametres(lecture.traiter(new LireParametresPharmacieRequete(contexte.locataireId())));
    }

    @PostMapping
    @Operation(operationId = "designerParametresPharmacie")
    public ResponseEntity<Void> designer(@RequestBody DesignationPharmacieDemande demande) {
        designation.traiter(new DesignerParametresPharmacieCommande(contexte.locataireId(),
                Optional.ofNullable(demande.catalogueVoiesId()), Optional.ofNullable(demande.catalogueUnitesId())));
        return ResponseEntity.noContent().build();
    }
}
