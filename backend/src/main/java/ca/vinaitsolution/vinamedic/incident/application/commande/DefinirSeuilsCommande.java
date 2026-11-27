package ca.vinaitsolution.vinamedic.incident.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Seuil (nombre de démasquages) et fenêtre en minutes ; une valeur absente est refusée sur son champ. */
public record DefinirSeuilsCommande(LocataireId locataire, Integer seuil, Integer fenetreMinutes) {
}
