package ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.ListerAdministrationsPatientRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.UsagerIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;

/** Administrations d'un usager, paginées ; un usager inconnu du tenant, dont celui d'un autre tenant, est introuvable (404). */
public class ListerAdministrationsPatientGestionnaire {

    private final AdministrationLecture lecture;
    private final RepertoirePatients patients;

    public ListerAdministrationsPatientGestionnaire(AdministrationLecture lecture, RepertoirePatients patients) {
        this.lecture = lecture;
        this.patients = patients;
    }

    public Page<AdministrationVue> traiter(ListerAdministrationsPatientRequete requete) {
        if (!patients.existe(requete.locataire(), requete.patient().toString())) {
            throw new UsagerIntrouvable();
        }
        return lecture.duPatient(requete.locataire(), new PatientRef(requete.patient()), requete.periode(),
                requete.pagination());
    }
}
