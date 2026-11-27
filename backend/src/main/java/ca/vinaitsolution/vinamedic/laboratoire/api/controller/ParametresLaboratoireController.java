package ca.vinaitsolution.vinamedic.laboratoire.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.laboratoire.api.dto.DesignationLaboratoireDemande;
import ca.vinaitsolution.vinamedic.laboratoire.api.dto.ParametresLaboratoireReponse;
import ca.vinaitsolution.vinamedic.laboratoire.api.mappeur.LaboratoireMappeur;
import ca.vinaitsolution.vinamedic.laboratoire.application.commande.DesignerParametresLaboratoireCommande;
import ca.vinaitsolution.vinamedic.laboratoire.application.commande.gestionnaire.DesignerParametresLaboratoireGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.LireParametresLaboratoireRequete;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.gestionnaire.LireParametresLaboratoireGestionnaire;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Paramètres du laboratoire du tenant : catalogues désignés et codes d'observation d'organisme (ST-01 bis, CA-6). */
@RestController
@RequestMapping("/api/v1/laboratoire/parametres")
public class ParametresLaboratoireController {

    private final ContexteLocataire contexte;
    private final LireParametresLaboratoireGestionnaire lecture;
    private final DesignerParametresLaboratoireGestionnaire designation;

    public ParametresLaboratoireController(ContexteLocataire contexte, LireParametresLaboratoireGestionnaire lecture,
                                           DesignerParametresLaboratoireGestionnaire designation) {
        this.contexte = contexte;
        this.lecture = lecture;
        this.designation = designation;
    }

    @GetMapping
    public ParametresLaboratoireReponse lire() {
        return LaboratoireMappeur.parametres(lecture.traiter(new LireParametresLaboratoireRequete(contexte.locataireId())));
    }

    @PostMapping
    public ResponseEntity<Void> designer(@RequestBody DesignationLaboratoireDemande demande) {
        designation.traiter(new DesignerParametresLaboratoireCommande(contexte.locataireId(),
                Optional.ofNullable(demande.catalogueSpecimensId()), Optional.ofNullable(demande.catalogueOrganismesId()),
                Objects.requireNonNullElse(demande.codesObservationOrganisme(), List.of())));
        return ResponseEntity.noContent().build();
    }
}
