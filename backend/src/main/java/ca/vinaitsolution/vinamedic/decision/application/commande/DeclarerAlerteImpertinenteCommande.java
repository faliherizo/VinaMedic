package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;

/** L'alerte est déclarée impertinente, avec son motif (EF-11 : alertes impertinentes limitées). */
public record DeclarerAlerteImpertinenteCommande(LocataireId locataire, AlerteId id, String motif, VersionAgregat versionLue,
                                                 Acteur auteur) {
}
