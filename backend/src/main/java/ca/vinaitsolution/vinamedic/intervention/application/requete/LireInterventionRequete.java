package ca.vinaitsolution.vinamedic.intervention.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;

/** Une intervention et son historique. */
public record LireInterventionRequete(LocataireId locataire, InterventionId id) {
}
