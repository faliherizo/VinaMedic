package ca.vinaitsolution.vinamedic.suivi.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Choix proposés à la création d'une liste : unités de la portée, spécialités des séjours en cours. */
public record LireOptionsListesRequete(LocataireId locataire) {
}
