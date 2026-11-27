package ca.vinaitsolution.vinamedic.identite.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Permissions de l'utilisateur de ce sujet dans le tenant, pour la requête en cours. */
public record ResoudrePermissionsRequete(LocataireId locataire, String sujet) {
}
