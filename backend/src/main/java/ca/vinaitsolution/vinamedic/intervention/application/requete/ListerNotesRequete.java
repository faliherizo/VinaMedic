package ca.vinaitsolution.vinamedic.intervention.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;

/** Notes d'une intervention du tenant. */
public record ListerNotesRequete(LocataireId locataire, InterventionId intervention) {
}
