package ca.vinaitsolution.vinamedic.referentiel.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Map;

public record CreerCatalogueCommande(LocataireId locataire, String code, Map<String, String> libelles, Acteur auteur) {
}
