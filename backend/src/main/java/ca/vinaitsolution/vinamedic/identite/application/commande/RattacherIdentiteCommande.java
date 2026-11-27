package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UtilisateurId;

/** Rattachement d'une identité du fournisseur du tenant à un compte, par l'administrateur. */
public record RattacherIdentiteCommande(LocataireId locataire, UtilisateurId utilisateur, String sujetExterne) {
}
