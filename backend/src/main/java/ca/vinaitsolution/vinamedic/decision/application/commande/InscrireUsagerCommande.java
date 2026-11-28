package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.LocalDate;

/** Inscrire au dépistage l'usager dont une donnée du jour {@code jourDonnee} vient d'être reçue (ADR 0048). */
public record InscrireUsagerCommande(LocataireId locataire, PatientRef patient, LocalDate jourDonnee) {
}
