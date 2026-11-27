package ca.vinaitsolution.vinamedic.locataire.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record SuspendreLocataireCommande(LocataireId locataire, String motif) {
}
