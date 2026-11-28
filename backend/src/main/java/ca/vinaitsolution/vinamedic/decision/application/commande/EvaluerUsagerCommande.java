package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Évaluer les règles en vigueur sur l'usager (EF-10). {@code jourDonnee} : jour de la donnée reçue (événement) qui fait suivre
 * l'usager par le passage quotidien ; absent lors d'une réévaluation.
 */
public record EvaluerUsagerCommande(LocataireId locataire, PatientRef patient, Optional<LocalDate> jourDonnee) {
}
