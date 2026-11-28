package ca.vinaitsolution.vinamedic.decision.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;

/** Une règle de dépistage, ses versions et sa version d'agrégat (ETag). */
public record LireRegleRequete(LocataireId locataire, RegleId id) {
}
