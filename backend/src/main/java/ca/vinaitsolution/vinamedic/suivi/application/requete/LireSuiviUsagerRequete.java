package ca.vinaitsolution.vinamedic.suivi.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

/** Suivi d'un usager, lu par cette personne (« est-ce moi ? »). */
public record LireSuiviUsagerRequete(LocataireId locataire, UsagerRef usager, Acteur lecteur) {
}
