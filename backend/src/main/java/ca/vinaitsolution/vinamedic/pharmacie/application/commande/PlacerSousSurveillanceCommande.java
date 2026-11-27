package ca.vinaitsolution.vinamedic.pharmacie.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;

import java.time.LocalDate;

/** La molécule entre sous surveillance à {@code effetDu}, à la demande de {@code auteur} (VM-01, CA-4 ; EF-24). */
public record PlacerSousSurveillanceCommande(LocataireId locataire, AntimicrobienId id, LocalDate effetDu, Acteur auteur) {
}
