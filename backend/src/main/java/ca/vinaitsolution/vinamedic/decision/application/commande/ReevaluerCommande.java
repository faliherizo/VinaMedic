package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Passage quotidien d'un tenant (ADR 0048) : reports échus réarmés, usagers suivis réévalués. */
public record ReevaluerCommande(LocataireId locataire) {
}
