package ca.vinaitsolution.vinamedic.integration.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Écouteurs MLLP du tenant (ST-15 règle 11). */
public record ListerEcouteursRequete(LocataireId locataire) {
}
