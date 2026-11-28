package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

/** Évaluer les règles en vigueur sur l'usager (EF-10), à la consommation de la boîte du dépistage (ADR 0048). */
public record EvaluerUsagerCommande(LocataireId locataire, PatientRef patient) {
}
