package ca.vinaitsolution.vinamedic.patient.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.critere.CriteresRecherchePatients;

public record RechercherPatientsRequete(LocataireId locataire, CriteresRecherchePatients criteres) {
}
