package ca.vinaitsolution.vinamedic.referentiel.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;

import java.util.Map;

/**
 * Nouveaux libellés d'un catalogue, saisis sur la version {@code versionLue} par {@code auteur} (EF-03). L'auteur est retiré du
 * contenu journalisé et en devient l'acteur (ADR 0013).
 */
public record ModifierCatalogueCommande(LocataireId locataire, CatalogueId catalogue, Map<String, String> libelles,
                                        VersionAgregat versionLue, Acteur auteur) {
}
