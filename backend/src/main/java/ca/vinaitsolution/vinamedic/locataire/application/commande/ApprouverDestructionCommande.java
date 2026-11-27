package ca.vinaitsolution.vinamedic.locataire.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record ApprouverDestructionCommande(LocataireId locataire, Acteur approbateur) {
}
