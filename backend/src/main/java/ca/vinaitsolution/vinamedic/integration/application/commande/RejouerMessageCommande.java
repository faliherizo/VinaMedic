package ca.vinaitsolution.vinamedic.integration.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;

/** Rejeu, par cet acteur et depuis l'écran des exceptions, d'un message en quarantaine après correction (EF-21, VM-04). */
public record RejouerMessageCommande(LocataireId locataire, MessageId message, Acteur acteur) {
}
