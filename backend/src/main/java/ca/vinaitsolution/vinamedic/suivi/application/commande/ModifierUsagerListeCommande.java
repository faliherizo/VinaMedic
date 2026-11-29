package ca.vinaitsolution.vinamedic.suivi.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.SaisieEntree;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

/** Annotation, retrait ou réinscription d'un usager de la liste, sur la version lue de son entrée (ADR 0040). */
public record ModifierUsagerListeCommande(LocataireId locataire, ListeTravailId liste, UsagerRef usager, SaisieEntree saisie,
                                          VersionAgregat versionLue, Acteur auteur) {
}
