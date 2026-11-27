package ca.vinaitsolution.vinamedic.referentiel.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.TypeIdentifiantId;

public record DesactiverTypeIdentifiantCommande(LocataireId locataire, TypeIdentifiantId type) {
}
