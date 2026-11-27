package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record InscrireUtilisateurCommande(LocataireId locataire, String sujet, String nomAffiche) {
}
