package ca.vinaitsolution.vinamedic.notification.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record PreparerNotificationsCommande(LocataireId locataire, String type) {
}
