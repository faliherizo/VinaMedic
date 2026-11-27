package ca.vinaitsolution.vinamedic.patient.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.critere.CriteresLecturePatients;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientResumeVue;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientVue;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.PatientId;

import java.util.Optional;

/** Projections des patients du tenant. */
public interface PatientLecture {

    Optional<PatientVue> consulter(LocataireId locataire, PatientId patient);

    Page<PatientResumeVue> rechercher(LocataireId locataire, CriteresLecturePatients criteres);
}
