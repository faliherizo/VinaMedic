package ca.vinaitsolution.vinamedic.identite.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UtilisateurId;

public record ListerIdentitesExternesRequete(LocataireId locataire, UtilisateurId utilisateur) {
}
