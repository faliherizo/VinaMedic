package ca.vinaitsolution.vinamedic.suivi.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.NomListe;

/** Nouveau nom d'une liste, sur la version lue (ADR 0040). */
public record RenommerListeTravailCommande(LocataireId locataire, ListeTravailId liste, NomListe nom, VersionAgregat versionLue,
                                           Acteur auteur) {
}
