package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UtilisateurId;

public record DetacherIdentiteCommande(LocataireId locataire, UtilisateurId utilisateur, IdentiteExterneId identite) {
}
