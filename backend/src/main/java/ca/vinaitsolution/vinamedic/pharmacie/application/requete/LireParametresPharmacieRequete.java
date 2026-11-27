package ca.vinaitsolution.vinamedic.pharmacie.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Paramètres de la pharmacie du tenant et choix proposés à l'écran. */
public record LireParametresPharmacieRequete(LocataireId locataire) {
}
