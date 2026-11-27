package ca.vinaitsolution.vinamedic.integration.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ConnecteurId;

/** Désactivation ({@code actif = false}) ou réactivation d'un connecteur. */
public record ChangerEtatConnecteurCommande(LocataireId locataire, ConnecteurId connecteur, boolean actif) {
}
