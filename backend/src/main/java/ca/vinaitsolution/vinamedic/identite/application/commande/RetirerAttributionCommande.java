package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.AttributionId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UtilisateurId;

public record RetirerAttributionCommande(LocataireId locataire, UtilisateurId utilisateur, AttributionId attribution) {
}
