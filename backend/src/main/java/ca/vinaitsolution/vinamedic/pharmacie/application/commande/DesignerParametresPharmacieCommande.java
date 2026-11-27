package ca.vinaitsolution.vinamedic.pharmacie.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;
import java.util.UUID;

/**
 * Le tenant désigne ses catalogues de voies et d'unités ; un catalogue absent retire sa désignation (VM-01, ADR 0041). Saisie sur
 * la version {@code versionLue} (If-Match) par {@code auteur} (ADR 0040).
 */
public record DesignerParametresPharmacieCommande(LocataireId locataire, Optional<UUID> catalogueVoies,
                                                  Optional<UUID> catalogueUnites, VersionAgregat versionLue, Acteur auteur) {
}
