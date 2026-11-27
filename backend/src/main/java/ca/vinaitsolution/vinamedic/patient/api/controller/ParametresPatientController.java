package ca.vinaitsolution.vinamedic.patient.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.patient.api.dto.ParametresPatientReponse;
import ca.vinaitsolution.vinamedic.patient.api.mappeur.PatientMappeur;
import ca.vinaitsolution.vinamedic.patient.application.requete.LireParametresPatientRequete;
import ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire.LireParametresPatientGestionnaire;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Catalogue des sexes désigné par le tenant dans le référentiel, et ses valeurs (ST-13 bis, ADR 0005). */
@RestController
@RequestMapping("/api/v1/patients/parametres")
public class ParametresPatientController {

    private final ContexteLocataire contexte;
    private final LireParametresPatientGestionnaire lecture;

    public ParametresPatientController(ContexteLocataire contexte, LireParametresPatientGestionnaire lecture) {
        this.contexte = contexte;
        this.lecture = lecture;
    }

    @GetMapping
    public ParametresPatientReponse lire() {
        return PatientMappeur.parametres(lecture.traiter(new LireParametresPatientRequete(contexte.locataireId())));
    }
}
