package ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.patient.application.port.PatientLecture;
import ca.vinaitsolution.vinamedic.patient.application.requete.ConsulterPatientRequete;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientVue;

import java.util.Optional;

public class ConsulterPatientGestionnaire {

    private final PatientLecture patients;

    public ConsulterPatientGestionnaire(PatientLecture patients) {
        this.patients = patients;
    }

    public Optional<PatientVue> traiter(ConsulterPatientRequete requete) {
        return patients.consulter(requete.locataire(), requete.patient());
    }
}
