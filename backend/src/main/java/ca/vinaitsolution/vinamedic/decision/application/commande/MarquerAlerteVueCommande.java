package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;

/** L'alerte nouvelle a été vue par {@code auteur} (EF-11). */
public record MarquerAlerteVueCommande(LocataireId locataire, AlerteId id, VersionAgregat versionLue, Acteur auteur) {
}
