package ca.vinaitsolution.vinamedic.patient.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.PatientId;

public record ConsulterPatientRequete(LocataireId locataire, PatientId patient) {
}
