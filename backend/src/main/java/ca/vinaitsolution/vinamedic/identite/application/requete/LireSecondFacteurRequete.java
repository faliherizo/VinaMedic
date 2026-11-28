package ca.vinaitsolution.vinamedic.identite.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

/** Second facteur de la personne connectée. */
public record LireSecondFacteurRequete(LocataireId locataire, SujetUtilisateur sujet) {
}
