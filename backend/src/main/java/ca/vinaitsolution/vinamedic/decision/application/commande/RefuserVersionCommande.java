package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;

/** Refus motivé du brouillon {@code numero} de la règle {@code id} (P6). */
public record RefuserVersionCommande(LocataireId locataire, RegleId id, int numero, String motif, VersionAgregat versionLue,
                                     Acteur auteur) {
}
