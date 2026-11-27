package ca.vinaitsolution.vinamedic.retention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.UUID;

/** Approuve, par une autre personne, puis exécute une demande de disposition (MT-08 c, CA-2). */
public record ApprouverDispositionCommande(LocataireId locataire, UUID disposition, Acteur approbateur) {
}
