package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Délai d'inactivité et, au besoin, durée absolue d'une session, saisis par l'administrateur des accès, en minutes. */
public record DefinirParametresSessionCommande(LocataireId locataire, Integer inactiviteMinutes, Integer dureeAbsolueMinutes) {
}
