package ca.vinaitsolution.vinamedic.configuration.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.List;

public record DefinirTableauDeBordCommande(LocataireId locataire, List<String> indicateurs, Acteur auteur) {
}
