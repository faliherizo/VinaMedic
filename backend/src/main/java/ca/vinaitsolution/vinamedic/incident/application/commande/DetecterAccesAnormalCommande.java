package ca.vinaitsolution.vinamedic.incident.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Une consultation sensible vient d'être consignée : vérifier si son acteur dépasse le seuil. */
public record DetecterAccesAnormalCommande(LocataireId locataire, String acteur, String nature) {
}
