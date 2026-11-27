package ca.vinaitsolution.vinamedic.pharmacie.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;

import java.time.LocalDate;

/**
 * La molécule cesse d'être surveillée à {@code effetDu} (exclu de la période), à la demande de {@code auteur} : elle cesse
 * d'alerter (VM-01, CA-4 ; EF-24).
 */
public record RetirerDeLaSurveillanceCommande(LocataireId locataire, AntimicrobienId id, LocalDate effetDu, Acteur auteur) {
}
