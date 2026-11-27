package ca.vinaitsolution.vinamedic.configuration.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.UUID;

public record PublierFormulaireCommande(LocataireId locataire, UUID formulaire, Acteur approbateur) {
}
