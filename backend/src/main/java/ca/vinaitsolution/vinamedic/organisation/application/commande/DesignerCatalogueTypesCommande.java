package ca.vinaitsolution.vinamedic.organisation.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Désignation du catalogue des types d'installation ; vide = plus aucun catalogue désigné. */
public record DesignerCatalogueTypesCommande(LocataireId locataire, Optional<UUID> catalogue) {
}
