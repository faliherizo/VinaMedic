package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Set;

public record CreerRoleCommande(LocataireId locataire, String code, String nom, Set<String> permissions) {
}
