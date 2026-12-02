package ca.vinaitsolution.vinamedic.pharmacie.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;

import java.time.LocalDate;

/** Annulation motivée d'une DDD qui n'a pas encore pris effet, sur la version lue (VM-01-R, CA-1 ; ADR 0057). */
public record AnnulerDddCommande(LocataireId locataire, AntimicrobienId id, String voie, LocalDate effetDu, String motif,
                                 VersionAgregat versionLue, Acteur auteur) {
}
