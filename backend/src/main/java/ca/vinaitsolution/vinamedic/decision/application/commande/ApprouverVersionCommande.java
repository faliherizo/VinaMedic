package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;

/** Approbation du brouillon {@code numero} de la règle {@code id} par {@code approbateur}, autre que son auteur (P6). */
public record ApprouverVersionCommande(LocataireId locataire, RegleId id, int numero, VersionAgregat versionLue,
                                       Acteur approbateur) {
}
