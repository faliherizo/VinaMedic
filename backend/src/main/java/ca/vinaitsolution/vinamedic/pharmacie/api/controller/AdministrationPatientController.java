package ca.vinaitsolution.vinamedic.pharmacie.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.AdministrationPatientReponse;
import ca.vinaitsolution.vinamedic.pharmacie.api.dto.AdministrationsPatientDemande;
import ca.vinaitsolution.vinamedic.pharmacie.api.mappeur.AdministrationMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.ListerAdministrationsPatientRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.ListerAdministrationsPatientGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeJours;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Antibiotiques administrés à un usager (VM-04, EF-25) : historique reçu des systèmes sources, paginé, le plus récent d'abord. */
@RestController
public class AdministrationPatientController {

    private final ContexteLocataire contexte;
    private final ListerAdministrationsPatientGestionnaire liste;

    public AdministrationPatientController(ContexteLocataire contexte, ListerAdministrationsPatientGestionnaire liste) {
        this.contexte = contexte;
        this.liste = liste;
    }

    @GetMapping("/api/v1/patients/{id}/administrations")
    @Operation(operationId = "listerAdministrationsPatient")
    public PageReponse<AdministrationPatientReponse> lister(@PathVariable("id") UUID patientId,
                                                            @ParameterObject @ModelAttribute AdministrationsPatientDemande demande) {
        PeriodeJours periode = new PeriodeJours(Optional.ofNullable(demande.du()), Optional.ofNullable(demande.au()));
        Pagination pagination = new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT));
        return AdministrationMappeur.administrations(liste.traiter(new ListerAdministrationsPatientRequete(
                contexte.locataireId(), patientId, periode, pagination)));
    }
}
