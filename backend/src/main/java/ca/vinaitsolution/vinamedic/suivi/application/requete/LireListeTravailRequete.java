package ca.vinaitsolution.vinamedic.suivi.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;

/** Une liste de travail et sa version (ETag). */
public record LireListeTravailRequete(LocataireId locataire, ListeTravailId liste) {
}
