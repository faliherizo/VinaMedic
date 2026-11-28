package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Passage quotidien d'un tenant (ADR 0048) : usagers aux reports échus et usagers suivis inscrits au dépistage. */
public record ReevaluerCommande(LocataireId locataire) {
}
