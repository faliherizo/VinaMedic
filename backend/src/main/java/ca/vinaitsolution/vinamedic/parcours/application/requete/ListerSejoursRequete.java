package ca.vinaitsolution.vinamedic.parcours.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef;

public record ListerSejoursRequete(LocataireId locataire, PatientRef patient) {
}
