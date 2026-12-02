package ca.vinaitsolution.vinamedic.pharmacie.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;

/** Annulation motivée du retrait de surveillance programmé, sur la version lue (VM-01-R, CA-3 ; ADR 0057). */
public record AnnulerRetraitCommande(LocataireId locataire, AntimicrobienId id, String motif, VersionAgregat versionLue,
                                     Acteur auteur) {
}
