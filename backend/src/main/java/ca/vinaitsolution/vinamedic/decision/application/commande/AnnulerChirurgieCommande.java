package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;

/** Annuler un cas chirurgical saisi par erreur, avec son motif, sur la version lue (ADR 0040). */
public record AnnulerChirurgieCommande(LocataireId locataire, ChirurgieId id, String motif, VersionAgregat versionLue,
                                       Acteur auteur) {
}
