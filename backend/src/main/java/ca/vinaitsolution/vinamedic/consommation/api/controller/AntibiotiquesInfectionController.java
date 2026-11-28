package ca.vinaitsolution.vinamedic.consommation.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.consommation.api.dto.AntibiotiquesInfectionReponse;
import ca.vinaitsolution.vinamedic.consommation.api.mappeur.ConsommationMappeur;
import ca.vinaitsolution.vinamedic.consommation.application.requete.LireAntibiotiquesInfectionRequete;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.LireAntibiotiquesInfectionGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.vue.FenetreInfectionVue;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.PatientIntrouvable;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Antibiotiques reçus par un usager avant un épisode infectieux et pendant son traitement (VM-07, EF-26) : fenêtres
 * {@code joursAvant} et {@code joursPendant} autour de {@code episodeLe}. Usager d'un autre tenant ou inconnu : 404.
 */
@RestController
public class AntibiotiquesInfectionController {

    private final ContexteLocataire contexte;
    private final LireAntibiotiquesInfectionGestionnaire lecture;

    public AntibiotiquesInfectionController(ContexteLocataire contexte, LireAntibiotiquesInfectionGestionnaire lecture) {
        this.contexte = contexte;
        this.lecture = lecture;
    }

    @GetMapping("/api/v1/patients/{id}/antibiotiques-infection")
    @Operation(operationId = "lireAntibiotiquesInfection")
    public AntibiotiquesInfectionReponse lire(@PathVariable("id") UUID patientId,
                                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate episodeLe,
                                              @RequestParam int joursAvant, @RequestParam int joursPendant) {
        return lecture.traiter(new LireAntibiotiquesInfectionRequete(contexte.locataireId(), patientId.toString(),
                        new FenetreInfectionVue(episodeLe, joursAvant, joursPendant)))
                .map(ConsommationMappeur::antibiotiques).orElseThrow(PatientIntrouvable::new);
    }
}
