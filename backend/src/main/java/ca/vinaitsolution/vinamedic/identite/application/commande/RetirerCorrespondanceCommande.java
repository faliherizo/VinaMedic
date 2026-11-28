package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CorrespondanceGroupeId;

/** Le groupe ne donnera plus ce rôle (effet à la connexion suivante). Journalisée (MT-05). */
public record RetirerCorrespondanceCommande(LocataireId locataire, CorrespondanceGroupeId id) {
}
