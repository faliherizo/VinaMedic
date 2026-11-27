package ca.vinaitsolution.vinamedic.pharmacie.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Le tenant désigne ses catalogues de voies et d'unités ; un catalogue absent retire sa désignation (VM-01, ADR 0041). */
public record DesignerParametresPharmacieCommande(LocataireId locataire, Optional<UUID> catalogueVoies,
                                                  Optional<UUID> catalogueUnites) {
}
