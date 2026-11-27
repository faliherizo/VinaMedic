package ca.vinaitsolution.vinamedic.patient.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.vue.IdentifiantProtegeVue;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.IdentifiantPatientId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.PatientId;

import java.util.Optional;

/** Lecture de la valeur chiffrée d'un identifiant d'un patient du tenant, pour un démasquage. */
public interface IdentifiantProtegeLecture {

    Optional<IdentifiantProtegeVue> lire(LocataireId locataire, PatientId patient, IdentifiantPatientId identifiant);
}
