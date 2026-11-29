package ca.vinaitsolution.vinamedic.suivi.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.SaisieEntree;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

/**
 * Ajout d'un usager à une liste, ou première décision sur un membre de la portée (annotation, retrait) : crée son entrée. Un
 * usager retiré qu'on ajoute de nouveau est réinscrit.
 */
public record InscrireUsagerListeCommande(LocataireId locataire, ListeTravailId liste, UsagerRef usager, SaisieEntree saisie,
                                          Acteur auteur) {
}
