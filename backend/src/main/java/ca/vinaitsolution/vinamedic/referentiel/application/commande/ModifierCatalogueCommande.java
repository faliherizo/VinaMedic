package ca.vinaitsolution.vinamedic.referentiel.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;

import java.util.Map;

public record ModifierCatalogueCommande(LocataireId locataire, CatalogueId catalogue, Map<String, String> libelles) {
}
