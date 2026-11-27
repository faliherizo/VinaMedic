package ca.vinaitsolution.vinamedic.laboratoire.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.LaboratoireLecture;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.ListerResultatsRequete;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;

/** Résultats d'un patient, paginés ; un patient inconnu du tenant, dont celui d'un autre tenant, est introuvable (404, écart E-10). */
public class ListerResultatsGestionnaire {

    private final LaboratoireLecture lecture;
    private final RepertoirePatients patients;

    public ListerResultatsGestionnaire(LaboratoireLecture lecture, RepertoirePatients patients) {
        this.lecture = lecture;
        this.patients = patients;
    }

    public Page<ResultatVue> traiter(ListerResultatsRequete requete) {
        if (!patients.existe(requete.locataire(), requete.patient().toString())) {
            throw new PatientInconnu();
        }
        return lecture.resultats(requete.locataire(), new PatientRef(requete.patient()), requete.pagination());
    }
}
